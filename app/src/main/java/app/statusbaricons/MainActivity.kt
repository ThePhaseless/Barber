package app.statusbaricons

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val TAG = "StatusBarIcons"
private const val SYSTEM_UI = "com.android.systemui"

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
                // shortcut: 44 small drawables read on the main thread, move the read to a background dispatcher
                // if the start gets slow.
                val iconSize = with(LocalDensity.current) { 24.dp.roundToPx() }
                val icons = remember { loadSlotIcons(context, iconSize) }
                IconsScreen(
                    hidden = hiddenSlots(raw),
                    icons = icons,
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

/**
 * The drawable of every slot, read from SystemUI's resources and scaled so its longer side is [size] pixels.
 * A slot whose drawable is missing or does not load has no entry, and the app shows it without an icon.
 */
@Suppress("DiscouragedApi") // The lookup is by name on purpose: the numeric ids change with every SystemUI build.
internal fun loadSlotIcons(context: Context, size: Int): Map<String, ImageBitmap> {
    val icons = mutableMapOf<String, ImageBitmap>()
    try {
        // SystemUI's context resolves framework theme attributes in its drawables; no code of SystemUI is loaded.
        val systemUi = context.createPackageContext(SYSTEM_UI, 0)
        for (slot in SLOT_GROUPS.flatMap { it.slots }) {
            try {
                val id = systemUi.resources.getIdentifier(slot.icon, "drawable", SYSTEM_UI)
                val drawable = systemUi.getDrawable(id)!!
                val scale = size.toFloat() / max(drawable.intrinsicWidth, drawable.intrinsicHeight)
                val width = (drawable.intrinsicWidth * scale).roundToInt().coerceAtLeast(1)
                val height = (drawable.intrinsicHeight * scale).roundToInt().coerceAtLeast(1)
                icons[slot.id] = drawable.toBitmap(width, height).asImageBitmap()
            } catch (e: Exception) {
                Log.w(TAG, "No icon for ${slot.id} (${slot.icon}): $e")
            }
        }
    } catch (e: Exception) {
        Log.w(TAG, "SystemUI resources are not readable: $e")
    }
    return icons
}

@Composable
private fun IconsScreen(
    hidden: Set<String>,
    icons: Map<String, ImageBitmap>,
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
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Medium) },
                subtitle = { Text(stringResource(R.string.subtitle)) },
                actions = {
                    TextButton(onClick = onReset, enabled = canWrite) { Text(stringResource(R.string.reset)) }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        // The start and end insets keep the content clear of the cutout and a side navigation bar in landscape.
        val start = innerPadding.calculateStartPadding(layoutDirection) + 16.dp
        val end = innerPadding.calculateEndPadding(layoutDirection) + 16.dp
        // The preview sits above the list, not in it, so it stays on screen while the rows scroll.
        Column(Modifier.padding(top = innerPadding.calculateTopPadding())) {
            if (icons.isNotEmpty()) {
                StatusBarPreview(hidden, icons, Modifier.padding(start = start, end = end, bottom = 8.dp))
            }
            LazyColumn(
                contentPadding = PaddingValues(
                    start = start,
                    end = end,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (!canWrite) item(key = "permission") { PermissionCard() }
                SLOT_GROUPS.forEach { group ->
                    item(key = group.title) {
                        Text(
                            stringResource(group.title),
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
                            // The box is there even without an icon, so the labels stay aligned.
                            leadingContent = {
                                Box(Modifier.size(24.dp)) {
                                    icons[slot.id]?.let {
                                        Icon(it, contentDescription = null, modifier = Modifier.matchParentSize())
                                    }
                                }
                            },
                            trailingContent = { Switch(checked = visible, onCheckedChange = null, enabled = canWrite) },
                        ) {
                            Text(stringResource(slot.label))
                        }
                    }
                }
            }
        }
    }
}

/** The icons of the slots that are switched on, in status bar order, wrapped onto as many lines as they need. */
@Composable
private fun StatusBarPreview(hidden: Set<String>, icons: Map<String, ImageBitmap>, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.preview_description)
    Surface(
        modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        FlowRow(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (id in STATUS_BAR_ORDER) {
                val icon = icons[id]
                if (icon != null && id !in hidden) {
                    Icon(
                        icon,
                        contentDescription = null,
                        modifier = Modifier.height(16.dp).aspectRatio(icon.width / icon.height.toFloat()),
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionCard() {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(stringResource(R.string.permission_body))
            SelectionContainer {
                Text(
                    "adb shell pm grant ${LocalContext.current.packageName} android.permission.WRITE_SECURE_SETTINGS",
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}
