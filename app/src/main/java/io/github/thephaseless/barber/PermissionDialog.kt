package io.github.thephaseless.barber

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The adb command that grants the permission. Built from the package name, so it cannot drift from the real id. */
internal fun grantCommand(packageName: String) =
    "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"

/**
 * [grantCommand] as the dialog draws it: the package and the permission on lines of their own, and a zero-width
 * space (U+200B) after every dot, so a line that is still too wide breaks there first; only a piece wider than the whole line breaks inside it. Not for
 * the clipboard.
 */
internal fun shownCommand(packageName: String) =
    grantCommand(packageName).replace(" $packageName ", "\n$packageName\n").replace(".", "." + Char(0x200B))

/** How to grant the permission, step by step. The caller closes it once the permission is there. */
@Composable
internal fun PermissionDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val command = grantCommand(context.packageName)
    val copyLabel = stringResource(R.string.permission_copy)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.large),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_symbol_vpn_key),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        },
        title = { Text(stringResource(R.string.permission_dialog_title)) },
        text = {
            // Scrolls where the steps do not fit: a large font size, a small screen, landscape.
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.permission_dialog_intro),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Step(1, stringResource(R.string.permission_step_1))
                Step(2, stringResource(R.string.permission_step_2))
                Step(3, stringResource(R.string.permission_step_3))
                Step(4, stringResource(R.string.permission_step_4))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    Text(
                        shownCommand(context.packageName),
                        // TalkBack reads the command itself, not the line breaks added for the eye.
                        modifier = Modifier.padding(12.dp).semantics { contentDescription = command },
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(stringResource(R.string.permission_note_oem), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.permission_note_no_computer), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            FilledTonalButton(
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

/** One numbered step. TalkBack reads the number and the text as one item. */
@Composable
private fun Step(number: Int, text: String) {
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // By the baseline, so the number sits on the first line of the text at every font size.
        Box(
            Modifier
                .alignByBaseline()
                .sizeIn(minWidth = 24.dp, minHeight = 24.dp) // grows with the font, so the number is never clipped
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                number.toString(),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Text(text, modifier = Modifier.alignByBaseline().weight(1f), color = MaterialTheme.colorScheme.onSurface)
    }
}
