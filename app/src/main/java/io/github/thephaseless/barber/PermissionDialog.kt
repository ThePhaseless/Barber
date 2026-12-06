package io.github.thephaseless.barber

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** The adb command that grants the permission. Built from the package name, so it cannot drift from the real id. */
internal fun grantCommand(packageName: String) =
    "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

/** How to grant the permission, step by step. The caller closes it once the permission is there. */
@Composable
internal fun PermissionDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val command = grantCommand(context.packageName)
    val copyLabel = stringResource(R.string.permission_copy)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.permission_dialog_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.permission_dialog_intro))
                Text(stringResource(R.string.permission_step_1))
                Text(stringResource(R.string.permission_step_2))
                Text(stringResource(R.string.permission_step_3))
                Text(stringResource(R.string.permission_step_4))
                SelectionContainer {
                    Text(command, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface)
                }
                Text(stringResource(R.string.permission_closing))
                Text(stringResource(R.string.permission_note_oem), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.permission_note_no_computer), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clip = ClipData.newPlainText(copyLabel, command)
                    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                    // Android 13 and later show their own confirmation of a copy.
                    if (Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(context, R.string.permission_copied, Toast.LENGTH_SHORT).show()
                    }
                },
            ) { Text(copyLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.permission_close)) } },
    )
}
