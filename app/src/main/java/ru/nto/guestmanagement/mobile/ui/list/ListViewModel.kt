package ru.nto.guestmanagement.mobile.ui.list

import android.os.Message
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer

class ListViewModel(
    private val appContainer: AppContainer
) : ViewModel() {

    private val api = RequestsApi(appContainer.httpClient)
    var listCards by mutableStateOf<List<RequestSummary>>(emptyList())
    var isLoading by mutableStateOf(false)

    var errorMessage by mutableStateOf<String?>(null)
    var offlineMessage by mutableStateOf<String?>(null)
    var selectedFilter by mutableStateOf<RequestStatus?>(null)
    var isLoaded by mutableStateOf(false)


    fun setFilter(filter: RequestStatus?) {
        if (selectedFilter == filter) return
        selectedFilter = filter
        isLoaded = false
        listCards = emptyList()
        errorMessage = null
        offlineMessage = null
        load(filter)
    }

    fun load(status: RequestStatus? = selectedFilter) {
        if (isLoading) return
        val code = appContainer.session.code

        viewModelScope.launch {
            isLoading = true
            errorMessage = null
            try {
                when (val result = api.list(code.toString(), status)) {
                    is ApiResult.Success -> {
                        listCards = result.value
                        isLoaded = true
                        errorMessage = null
                        offlineMessage = null
                    }
                    else -> {
                        errorLoad("Неизвестная ошибка")
                    }
                }
            } catch (e: Exception) {
                errorLoad("Ошибка")
            } finally {
                isLoading = false
            }
        }
    }

    private fun errorLoad(message: String) {
        if (isLoaded) {
            errorMessage = null
            offlineMessage = "Нет связи"
        } else {
            errorMessage = message
            offlineMessage = null
        }
    }
}