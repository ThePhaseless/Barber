package io.github.thephaseless.barber

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

/** The updater's news: a newer release, the download, a failure. Draws nothing while there is none. */
@Composable
internal fun UpdateCard(updater: Updater, modifier: Modifier = Modifier) {
    val state = updater.state
    if (state == UpdateState.Idle) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // TalkBack reads the news as it changes: checking, up to date, available, failed. The progress bar
            // stays outside, or every downloaded block would be read out.
            Column(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (state) {
                    UpdateState.Idle -> Unit

                    UpdateState.Checking -> Text(stringResource(R.string.update_checking))

                    UpdateState.UpToDate -> Text(stringResource(R.string.update_up_to_date))

                    is UpdateState.Available -> {
                        Text(
                            stringResource(R.string.update_available, state.release.version),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                        Text(stringResource(R.string.update_available_body))
                    }

                    is UpdateState.Downloading -> Text(
                        stringResource(R.string.update_downloading, state.release.version),
                    )

                    is UpdateState.Installing -> Text(stringResource(R.string.update_installing))

                    is UpdateState.Failed -> {
                        Text(
                            stringResource(R.string.update_failed),
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                        Text(stringResource(state.failure.message))
                    }
                }
            }
            if (state == UpdateState.Checking) {
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else if (state is UpdateState.Downloading) {
                LinearWavyProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
            }
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (state) {
                    UpdateState.Checking, is UpdateState.Downloading -> Unit

                    // The way out when the confirmation screen did not open or was left without an answer.
                    is UpdateState.Installing -> {
                        TextButton(onClick = updater::cancel) { Text(stringResource(R.string.update_cancel)) }
                        if (updater.canConfirm) {
                            TextButton(onClick = updater::confirm) { Text(stringResource(R.string.update_confirm)) }
                        }
                    }

                    is UpdateState.Available -> {
                        TextButton(onClick = updater::dismiss) { Text(stringResource(R.string.update_later)) }
                        FilledTonalButton(onClick = { updater.install(state.release) }) {
                            Text(stringResource(R.string.update_install))
                        }
                    }

                    else -> TextButton(onClick = updater::dismiss) { Text(stringResource(R.string.update_ok)) }
                }
            }
        }
    }
}

/** The updater's two entries of the top bar menu. [onDone] closes the menu. */
@Composable
internal fun UpdateMenuItems(updater: Updater, onDone: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(R.string.update_menu_check)) },
        onClick = {
            updater.checkNow()
            onDone()
        },
    )
    DropdownMenuItem(
        text = { Text(stringResource(R.string.update_menu_automatic)) },
        onClick = { updater.setAutomaticChecks(!updater.automatic) },
        // The row is the checkbox for TalkBack; the Checkbox itself takes no clicks.
        modifier = Modifier.semantics {
            role = Role.Checkbox
            toggleableState = ToggleableState(updater.automatic)
        },
        trailingIcon = { Checkbox(checked = updater.automatic, onCheckedChange = null) },
    )
}
