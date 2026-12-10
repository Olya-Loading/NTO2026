package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { CreateRequestViewModel(container) }
    val state = viewModel.state

    LaunchedEffect(state.destination) {
        when (state.destination) {
            FormDestination.CREATED -> onCreated()
            FormDestination.SESSION_EXPIRED -> onSessionExpired()
            null -> Unit
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.form_title), style = MaterialTheme.typography.titleLarge)

            for (field in FormField.entries) {
                val clientError = state.clientErrors[field]
                val serverError = state.serverErrors[field]

                val error = when {
                    serverError != null -> serverError
                    clientError != null -> stringResource(clientError)
                    else -> null
                }

                val keyboardType = if (field == FormField.PHONE) {
                    KeyboardType.Phone
                } else {
                    KeyboardType.Text
                }

                FormInput(
                    label = stringResource(field.label),
                    value = state.input(field),
                    error = error,
                    inputTag = field.inputTag,
                    errorTag = field.errorTag,
                    keyboardType = keyboardType,
                    onValueChange = { viewModel.changeField(field, it) },
                )
            }
        }

        Column(Modifier.padding(vertical = 4.dp)) {
            val commonError = state.commonError

            if (commonError != null) {
                Text(
                    text = stringResource(commonError),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("form_error_common"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onBack, modifier = Modifier.testTag("form_back")) {
                    Text(stringResource(R.string.action_back))
                }
                Button(
                    onClick = { viewModel.submit() },
                    enabled = !state.isLoading,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("form_submit"),
                ) {
                    Text(stringResource(R.string.form_submit))
                }
                if (state.isLoading) {
                    CircularProgressIndicator(Modifier
                        .size(24.dp)
                        .testTag("form_loading"))
                }
            }
        }
    }
}
