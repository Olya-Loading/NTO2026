package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { ListViewModel(container) }
    val state = viewModel.state
    val actionsEnabled = state.session == ListSession.ACTIVE
    val buttonPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)

    ResumeEffect { viewModel.refresh() }

    LaunchedEffect(state.session) {
        when (state.session) {
            ListSession.LOGGED_OUT -> onLogout()
            ListSession.EXPIRED -> onSessionExpired()
            else -> Unit
        }
    }

    Column(Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .padding(horizontal = 12.dp)) {
        Text(
            text = stringResource(R.string.list_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = {
                    if (viewModel.leaveList()) {
                        onAddRequest()
                    }
                },
                enabled = actionsEnabled,
                contentPadding = buttonPadding,
                modifier = Modifier
                    .weight(1f)
                    .testTag("requests_add"),
            ) {
                Text(stringResource(R.string.action_add))
            }
            OutlinedButton(
                onClick = { viewModel.refresh() },
                enabled = actionsEnabled,
                contentPadding = buttonPadding,
                modifier = Modifier.testTag("requests_refresh"),
            ) {
                Text(stringResource(R.string.action_refresh))
            }
            OutlinedButton(
                onClick = { viewModel.logout() },
                enabled = actionsEnabled,
                contentPadding = buttonPadding,
                modifier = Modifier.testTag("requests_logout"),
            ) {
                Text(stringResource(R.string.action_logout))
            }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (filter in RequestFilter.entries) {
                FilterChip(
                    selected = state.filter == filter,
                    enabled = actionsEnabled,
                    onClick = { viewModel.selectFilter(filter) },
                    label = {
                        Text(
                            stringResource(filter.label),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    modifier = Modifier.testTag(filter.tag),
                )
            }
        }

        if (!actionsEnabled) {
            return@Column
        }

        val notice = state.notice
        if (notice != null) {
            val text = when (notice) {
                ListNotice.LOAD_ERROR -> stringResource(R.string.list_error)
                ListNotice.OFFLINE -> stringResource(R.string.offline)
                ListNotice.SESSION_CLEAR_ERROR -> "Не удалось завершить сеанс. Попробуйте ещё раз"
            }
            val tag = if (notice == ListNotice.OFFLINE) "requests_offline" else "requests_error"
            Text(
                text,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .testTag(tag)
            )
        }

        val requests = state.requests
        when {
            requests == null -> {
                if (state.isRefreshing) {
                    CircularProgressIndicator(Modifier
                        .padding(12.dp)
                        .size(24.dp))
                }
            }

            requests.isEmpty() -> Text(
                text = stringResource(R.string.list_empty),
                modifier = Modifier
                    .padding(12.dp)
                    .testTag("requests_empty"),
            )

            else -> key(state.filter) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    itemsIndexed(requests, key = { _, request -> request.id }) { index, request ->
                        CardProfile(
                            card = request,
                            onClick = {
                                if (viewModel.leaveList()) {
                                    onOpenDetails(request.id)
                                }
                            },
                            modifier = Modifier.testTag("requests_pos_$index"),
                        )
                    }
                }
            }
        }
    }
}
