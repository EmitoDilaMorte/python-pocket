package dev.pythonbook.pocket.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.pythonbook.pocket.BuildConfig
import dev.pythonbook.pocket.R
import dev.pythonbook.pocket.data.ReaderSettings
import dev.pythonbook.pocket.runner.LocalToolState
import dev.pythonbook.pocket.update.UpdateState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: ReaderSettings,
    updateState: UpdateState,
    localState: LocalToolState,
    onDismiss: () -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onClearProgress: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenPlayground: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val uriHandler = LocalUriHandler.current

    var confirmClear by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
            )

            SectionTitle(stringResource(R.string.settings_section_execution))

            Text(
                text = toolchainSummary(localState),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (localState is LocalToolState.Ready) {
                TextButton(onClick = onOpenPlayground) {
                    Text(stringResource(R.string.playground_open))
                }
            } else {
                Text(
                    text = stringResource(R.string.playground_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            SectionTitle(stringResource(R.string.settings_section_reading))

            Text(
                text = stringResource(R.string.settings_text_size) + ": " +
                    stringResource(R.string.settings_text_size_value, settings.textZoom),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = settings.textZoom.toFloat(),
                onValueChange = { onTextZoomChange(it.toInt()) },
                valueRange = ReaderSettings.MIN_TEXT_ZOOM.toFloat()..ReaderSettings.MAX_TEXT_ZOOM.toFloat(),
                steps = 6,
            )

            Text(
                text = stringResource(R.string.settings_clear_progress_summary),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { confirmClear = true }) {
                Text(stringResource(R.string.settings_clear_progress))
            }

            HorizontalDivider()

            SectionTitle(stringResource(R.string.settings_section_about))

            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onCheckForUpdates,
                    enabled = updateState != UpdateState.Checking,
                ) {
                    Text(stringResource(R.string.settings_check_updates))
                }
            }

            UpdateStatus(updateState) { url -> uriHandler.openUri(url) }

            TextButton(onClick = { showLicenses = true }) {
                Text(stringResource(R.string.settings_licenses))
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.settings_clear_progress)) },
            text = { Text(stringResource(R.string.settings_clear_progress_summary)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        onClearProgress()
                    },
                ) {
                    Text(stringResource(R.string.settings_clear_progress))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.settings_close))
                }
            },
        )
    }

    if (showLicenses) {
        AlertDialog(
            onDismissRequest = { showLicenses = false },
            title = { Text(stringResource(R.string.licenses_title)) },
            text = {
                Text(
                    text = stringResource(R.string.licenses_body),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenses = false }) {
                    Text(stringResource(R.string.licenses_close))
                }
            },
        )
    }
}

@Composable
private fun toolchainSummary(state: LocalToolState): String = when (state) {
    LocalToolState.Unknown -> stringResource(R.string.settings_toolchain_checking)
    is LocalToolState.Installing -> stringResource(
        R.string.settings_toolchain_installing,
        state.bytesWritten / (1024 * 1024),
    )

    LocalToolState.Ready -> stringResource(R.string.settings_toolchain_ready)
    LocalToolState.Failed -> stringResource(R.string.settings_toolchain_failed)
    LocalToolState.NotPackaged -> stringResource(R.string.settings_toolchain_missing)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun UpdateStatus(state: UpdateState, onOpen: (String) -> Unit) {
    when (state) {
        UpdateState.Idle -> Unit

        UpdateState.Checking -> Text(
            text = stringResource(R.string.settings_check_updates) + "…",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Start,
        )

        UpdateState.UpToDate -> Text(
            text = stringResource(R.string.settings_update_current),
            style = MaterialTheme.typography.bodySmall,
        )

        UpdateState.Unavailable -> Text(
            text = stringResource(R.string.settings_updates_unavailable),
            style = MaterialTheme.typography.bodySmall,
        )

        UpdateState.Error -> Text(
            text = stringResource(R.string.settings_update_error),
            style = MaterialTheme.typography.bodySmall,
        )

        is UpdateState.Available -> Column {
            Text(
                text = stringResource(R.string.settings_update_available, state.version),
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.url.isNotBlank()) {
                Button(onClick = { onOpen(state.url) }) {
                    Text(stringResource(R.string.settings_update_open))
                }
            }
        }
    }
}
