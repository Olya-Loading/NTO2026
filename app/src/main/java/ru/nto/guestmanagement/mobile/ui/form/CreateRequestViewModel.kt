package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.ErrorBody
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.TimeProvider
import java.time.LocalDateTime
import kotlin.collections.orEmpty

internal class ApiHttpException(
    val code: Int,
    val errorBody: ErrorBody? = null
) : Exception("HTTP $code")

data class FormState(
    val body: CreateRequestBody = CreateRequestBody(
        fullName = "",
        phone = "",
        organization = "",
        purpose = "",
        validFrom = null,
        validTo = null
    ),
    val date: String = "",
    val timeFrom: String = "",
    val timeTo: String = "",
    val dateError: String? = null,
    val validFromError: String? = null,
    val validToError: String? = null,
    val serverErrors: Map<String, String> = emptyMap(),
    val generalError: String? = null,
    val isSubmittedOnce: Boolean = false,
    val isLoading: Boolean = false
)
fun validateForm(state: FormState, now: LocalDateTime): FormState {
    val date = parseDate(state.date)
    val from = parseTime(state.timeFrom)
    val to = parseTime(state.timeTo)

    val dateErr = if (date == null) "Неверный формат или несуществующая дата" else null

    val fromErr = when {
        from == null -> "Неверный формат времени"
        date != null && LocalDateTime.of(date, from).isBefore(now) ->
            "Время начала раньше текущего"
        else -> null
    }
    val toErr = when {
        to == null -> "Неверный формат времени"
        from != null && !to.isAfter(from) ->
            "Время окончания должно быть позже начала"
        else -> null
    }
    return state.copy(
        dateError = dateErr,
        validFromError = fromErr,
        validToError = toErr
    )
}
class CreateRequestViewModel(
    private val timeProvider: TimeProvider,
    private val sendRequest: suspend (CreateRequestBody) -> Result<RequestDetails>
) : ViewModel() {

    var state by mutableStateOf(FormState())
        private set

    fun onFieldChange(
        fullName: String = state.body.fullName.orEmpty(),
        phone: String = state.body.phone.orEmpty(),
        organization: String = state.body.organization.orEmpty(),
        purpose: String = state.body.purpose.orEmpty(),
        date: String = state.date,
        timeFrom: String = state.timeFrom,
        timeTo: String = state.timeTo
    ) {
        val nextServerErrors = state.serverErrors.toMutableMap()
        if (fullName != state.body.fullName) nextServerErrors.remove("fullName")
        if (phone != state.body.phone) nextServerErrors.remove("phone")
        if (organization != state.body.organization) nextServerErrors.remove("organization")
        if (purpose != state.body.purpose) nextServerErrors.remove("purpose")
        if (timeFrom != state.timeFrom) nextServerErrors.remove("validFrom")
        if (timeTo != state.timeTo) nextServerErrors.remove("validTo")
        val updated = state.copy(
            body = state.body.copy(
                fullName = fullName,
                phone = phone,
                organization = organization,
                purpose = purpose
            ),
            date = date,
            timeFrom = timeFrom,
            timeTo = timeTo,
            serverErrors = nextServerErrors,
            generalError = null
        )
        state = if (updated.isSubmittedOnce) {
            validateForm(updated, timeProvider.now())
        } else {
            updated
        }
    }
    fun onSubmitClick(onSuccessNavigate: () -> Unit) {
        if (state.isLoading) return

        val checked = validateForm(
            state.copy(isSubmittedOnce = true, generalError = null),
            timeProvider.now()
        )
        state = checked
        if (checked.dateError != null || checked.validFromError != null || checked.validToError != null) {
            return
        }
        val date = parseDate(checked.date) ?: return
        val from = parseTime(checked.timeFrom) ?: return
        val to = parseTime(checked.timeTo) ?: return

        val requestBody = CreateRequestBody(
            fullName = checked.body.fullName?.trim()?.ifEmpty { null },
            phone = checked.body.phone?.trim()?.ifEmpty { null },
            organization = checked.body.organization?.trim()?.ifEmpty { null },
            purpose = checked.body.purpose?.trim()?.ifEmpty { null },
            validFrom = formatForApi(date, from),
            validTo = formatForApi(date, to)
        )

        viewModelScope.launch {
            state = state.copy(isLoading = true)
            try {
                sendRequest(requestBody).getOrThrow()
                onSuccessNavigate()
            } catch (e: ApiHttpException) {
                when (e.code) {
                    400 -> state = state.copy(
                        serverErrors = e.errorBody?.errors.orEmpty()
                    )
                    409 -> state = state.copy(
                        generalError = "На это время уже есть заявка для указанного телефона"
                    )
                    else -> state = state.copy(
                        generalError = "Ошибка сервера. Попробуйте ещё раз"
                    )
                }
            } catch (_: Exception) {
                state = state.copy(
                    generalError = "Нет соединения с интернетом. Попробуйте ещё раз"
                )
            } finally {
                state = state.copy(isLoading = false)
            }
        }
    }
}