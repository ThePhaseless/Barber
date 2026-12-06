package io.github.thephaseless.barber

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun IconsScreen(model: MainViewModel, onShowInstructions: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    // The default row colour (surface) equals the page colour, which would hide the segments and their gaps.
    val rowColors = MaterialTheme.colorScheme.surfaceContainer.let {
        ListItemDefaults.segmentedColors(containerColor = it, disabledContainerColor = it)
    }
    val layoutDirection = LocalLayoutDirection.current
    val canWrite = model.canWrite
    val hidden = model.hidden
    val icons = model.icons
    val groups = remember(model.slots) { groupedSlots(model.slots) }
    val listState = rememberLazyListState()
    // The kind of news, not the state: download progress is a new state per block and must not move the list.
    val updateKind = model.updater.state::class
    val updateShown = updateKind != UpdateState.Idle::class
    // The kind the list last scrolled for. A new composition starts from the current one, so a rotation keeps the position.
    var scrolledFor by remember { mutableStateOf(updateKind) }
    // A card added or changed while the first row is not on screen would not be seen, so the list goes back to its top.
    LaunchedEffect(updateKind) {
        if (updateKind != scrolledFor) {
            scrolledFor = updateKind
            // Not scrollToItem: that one is cancelled while a finger drags the list.
            if (updateShown) listState.requestScrollToItem(0)
        }
    }
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Medium) },
                subtitle = { Text(stringResource(R.string.subtitle)) },
                actions = {
                    TextButton(onClick = model::reset, enabled = canWrite) { Text(stringResource(R.string.reset)) }
                    if (model.updater.supported) UpdateMenu(model.updater)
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
            // Nothing to show until the icons have loaded.
            if (icons.isNotEmpty()) {
                StatusBarPreview(model.slots, hidden, icons, Modifier.padding(start = start, end = end, bottom = 8.dp))
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    start = start,
                    end = end,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                if (!canWrite) item(key = "permission") { PermissionCard(onShowInstructions) }
                // With the list's own gap this makes the 8 dp that separates the other blocks.
                if (updateShown) {
                    item(key = "update") {
                        UpdateCard(model.updater, if (canWrite) Modifier else Modifier.padding(top = 6.dp))
                    }
                }
                groups.forEach { (group, ids) ->
                    if (ids.isEmpty()) return@forEach
                    item(key = group) {
                        Text(
                            stringResource(group.title),
                            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleMediumEmphasized,
                        )
                    }
                    // Prefixed: a slot's name comes from the device and could equal one of the other keys.
                    itemsIndexed(ids, key = { _, id -> "slot:$id" }) { index, id ->
                        val visible = id !in hidden
                        SegmentedListItem(
                            onClick = { model.setVisible(id, !visible) },
                            shapes = ListItemDefaults.segmentedShapes(index, ids.size),
                            colors = rowColors,
                            // The row is the switch for TalkBack; the Switch itself takes no clicks.
                            modifier = Modifier.semantics {
                                role = Role.Switch
                                toggleableState = ToggleableState(visible)
                            },
                            enabled = canWrite,
                            supportingContent = { Text(id) },
                            // The box is there before the icons have loaded, so the labels do not jump.
                            leadingContent = {
                                Box(Modifier.size(24.dp)) {
                                    icons[id]?.let {
                                        Icon(it, contentDescription = null, modifier = Modifier.matchParentSize())
                                    }
                                }
                            },
                            trailingContent = { Switch(checked = visible, onCheckedChange = null, enabled = canWrite) },
                        ) {
                            Text(KNOWN_BY_ID[id]?.let { stringResource(it.label) } ?: readableName(id))
                        }
                    }
                }
                item(key = "compatibility") {
                    Text(
                        stringResource(R.string.compatibility_note),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateMenu(updater: Updater) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(painterResource(R.drawable.ic_symbol_more_vert), stringResource(R.string.menu_more))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            UpdateMenuItems(updater, onDone = { open = false })
        }
    }
}

/** The icons of the slots that are switched on, in status bar order, wrapped onto as many lines as they need. */
@Composable
private fun StatusBarPreview(
    slots: List<String>,
    hidden: Set<String>,
    icons: Map<String, ImageBitmap>,
    modifier: Modifier = Modifier,
) {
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
            for (id in previewOrder(slots)) {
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
private fun PermissionCard(onShowInstructions: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.permission_title), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(stringResource(R.string.permission_body))
            TextButton(onClick = onShowInstructions, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.permission_show))
            }
        }
    }
}
