package app.statusbaricons

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var raw by mutableStateOf<String?>(null)
    private var canWrite by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            // MaterialExpressiveTheme falls back to a fixed light scheme, so pass the wallpaper colours.
            MaterialExpressiveTheme(
                colorScheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
            ) {
                // The grant arrives over adb while the app is open, so no lifecycle event announces it.
                LaunchedEffect(canWrite) {
                    // Only while the activity is on screen: a delay loop would otherwise keep ticking in the background.
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (!canWrite) {
                            delay(1000)
                            refresh()
                        }
                    }
                }
                IconsScreen(
                    hidden = hiddenSlots(raw),
                    canWrite = canWrite,
                    onToggle = { slot, visible -> update { withSlot(it, slot, hidden = !visible) } },
                    onReset = { update { null } },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        canWrite = checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
        try {
            raw = Settings.Secure.getString(contentResolver, ICON_BLACKLIST)
        } catch (e: SecurityException) {
            canWrite = false
        }
    }

    /**
     * Writes what [change] makes of the value the system holds at this moment, not of the copy on screen,
     * so a change made outside the app while it was open is kept. Null clears the setting (system default).
     */
    private fun update(change: (String?) -> String?) {
        try {
            val current = Settings.Secure.getString(contentResolver, ICON_BLACKLIST)
            Settings.Secure.putString(contentResolver, ICON_BLACKLIST, change(current))
            refresh()
        } catch (e: SecurityException) {
            canWrite = false
        }
    }
}

@Composable
private fun IconsScreen(
    hidden: Set<String>,
    canWrite: Boolean,
    onToggle: (slot: String, visible: Boolean) -> Unit,
    onReset: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // The default row colour (surface) equals the page colour, which would hide the segments and their gaps.
    val rowColors = MaterialTheme.colorScheme.surfaceContainer.let {
        ListItemDefaults.segmentedColors(containerColor = it, disabledContainerColor = it)
    }
    val layoutDirection = LocalLayoutDirection.current
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Ikony paska stanu", fontWeight = FontWeight.Medium) },
                subtitle = { Text("Wybierz, które ikony mają być widoczne") },
                actions = { TextButton(onClick = onReset, enabled = canWrite) { Text("Przywróć domyślne") } },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            // The start and end insets keep rows clear of the cutout and a side navigation bar in landscape.
            contentPadding = PaddingValues(
                start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp,
                end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp,
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            if (!canWrite) item(key = "permission") { PermissionCard() }
            SLOT_GROUPS.forEach { group ->
                item(key = group.title) {
                    Text(
                        group.title,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                    )
                }
                itemsIndexed(group.slots, key = { _, slot -> slot.id }) { index, slot ->
                    val visible = slot.id !in hidden
                    SegmentedListItem(
                        onClick = { onToggle(slot.id, !visible) },
                        shapes = ListItemDefaults.segmentedShapes(index, group.slots.size),
                        colors = rowColors,
                        // The row is the switch for TalkBack; the Switch itself takes no clicks.
                        modifier = Modifier.semantics {
                            role = Role.Switch
                            toggleableState = ToggleableState(visible)
                        },
                        enabled = canWrite,
                        supportingContent = { Text(slot.id) },
                        trailingContent = { Switch(checked = visible, onCheckedChange = null, enabled = canWrite) },
                    ) {
                        Text(slot.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionCard() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Brak uprawnienia", style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                "Aplikacja zmieni ikony dopiero po nadaniu uprawnienia. " +
                    "Podłącz telefon do komputera i uruchom raz to polecenie:",
            )
            SelectionContainer {
                Text(
                    "adb shell pm grant ${LocalContext.current.packageName} android.permission.WRITE_SECURE_SETTINGS",
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}
