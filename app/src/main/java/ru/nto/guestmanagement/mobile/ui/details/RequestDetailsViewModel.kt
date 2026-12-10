package ru.nto.guestmanagement.mobile.ui.details

import android.net.http.HttpException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.form.CreateRequestViewModel
class RequestDetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long
) : ViewModel() {

    var details: RequestDetails? by mutableStateOf(null)
    var isLoading: Boolean by mutableStateOf(false)
    var isCancelling: Boolean by mutableStateOf(false)

    var loadError: String? by mutableStateOf(null)
    var cancelError: String? by mutableStateOf(null)

    var isAlreadyReviewed: Boolean by mutableStateOf(false)
    var needRefreshList: Boolean by mutableStateOf(false)
    var showCancelDialog: Boolean by mutableStateOf(false)

    var isSessionExpired: Boolean by mutableStateOf(false)
    var shouldGoBack: Boolean by mutableStateOf(false)

    fun load() {
        viewModelScope.launch {
            isLoading = true
            loadError = null
            try {
                details = container.requestRepository.getRequestDetails(requestId)
            } catch (e: ResponseException) {
                val code = e.response.status.value
                if (code == 401) {
                    isSessionExpired = true
                } else if (details == null && code == 404) {
                    loadError = "Заявка не найдена"
                } else {
                    loadError = "Нет связи"
                }
            } catch (e: Exception) {
                loadError = "Нет связи"
            }
            isLoading = false
        }
    }

    fun cancel() {
        showCancelDialog = false
        viewModelScope.launch {
            isCancelling = true
            cancelError = null
            try {
                container.requestRepository.cancelRequest(requestId)
                details = details?.copy(status = RequestStatus.CANCELLED)
                needRefreshList = true
            } catch (e: ResponseException) {
                val code = e.response.status.value
                if (code == 401) {
                    isSessionExpired = true
                } else if (code == 409) {
                    isAlreadyReviewed = true
                    needRefreshList = true
                    load()
                } else {
                    cancelError = "Нет связи"
                }
            } catch (e: Exception) {
                cancelError = "Нет связи"
            }
            isCancelling = false
        }
    }

    fun back() {
        if (needRefreshList) {
            container.notifyRequestsUpdated()
        }
        shouldGoBack = true
    }
}