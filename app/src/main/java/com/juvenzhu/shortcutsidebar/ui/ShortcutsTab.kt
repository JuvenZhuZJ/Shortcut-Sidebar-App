package com.juvenzhu.shortcutsidebar.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.ShortcutSet
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import com.juvenzhu.shortcutsidebar.overlay.ShortcutIconFactory
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppInfo
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ShortcutsTab(
    settings: SidebarSettings,
    permissions: PermissionSnapshot,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val sets = settings.normalized().shortcutSets

    var selectedSetId by remember(sets) {
        mutableStateOf(
            if (sets.any { it.id == settings.rightEdge.assignedSetId }) settings.rightEdge.assignedSetId
            else sets.first().id
        )
    }
    val activeSet = sets.firstOrNull { it.id == selectedSetId } ?: sets.first()
    var previewLayoutOverride by remember(activeSet.id) { mutableStateOf<SidebarLayoutStyle?>(null) }

    // Undo / Redo history per active Shortcut Set (capped at 30 entries)
    val undoStack = remember(activeSet.id) { mutableStateListOf<List<ShortcutItem>>() }
    val redoStack = remember(activeSet.id) { mutableStateListOf<List<ShortcutItem>>() }

    var allApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        allApps = withContext(Dispatchers.IO) {
            InstalledAppsProvider.loadLaunchableApps(context)
        }
    }

    var showNewSetDialog by remember { mutableStateOf(false) }
    var showRenameSetDialog by remember { mutableStateOf(false) }
    var showScenarioAppsDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showToggleDialog by remember { mutableStateOf(false) }
    var showSystemDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<ShortcutItem.FolderShortcut?>(null) }

    fun updateActiveSet(transform: (ShortcutSet) -> ShortcutSet) {
        onUpdateSettings { current ->
            val updatedSets = current.normalized().shortcutSets.map { s ->
                if (s.id == activeSet.id) transform(s) else s
            }
            current.copy(shortcutSets = updatedSets)
        }
    }

    fun pushUndoSnapshot(snapshot: List<ShortcutItem>) {
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.add(snapshot)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun updateItemsWithHistory(transform: (List<ShortcutItem>) -> List<ShortcutItem>) {
        val before = activeSet.items
        val after = transform(before)
        if (after != before) {
            pushUndoSnapshot(before)
            updateActiveSet { it.copy(items = after) }
        }
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        val previous = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(activeSet.items)
        updateActiveSet { it.copy(items = previous) }
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(activeSet.items)
        updateActiveSet { it.copy(items = next) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        // 1. GOVERNING SHORTCUT SETS CARD
        item(key = "shortcut_sets_manager") {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Shortcut Sets", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "L = Left Edge · R = Right Edge · ✦ = App Scenario",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Set selector chips (with L, R, and Scenario ✦ badges)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sets.forEach { set ->
                            val isLeft = settings.leftEdge.assignedSetId == set.id
                            val isRight = settings.rightEdge.assignedSetId == set.id
                            val hasScenario = set.triggerAppPackages.isNotEmpty()
                            val countLabel = if (set.isRecentAppsSet) set.recentAppsCount else set.items.size
                            FilterChip(
                                selected = set.id == activeSet.id,
                                onClick = { selectedSetId = set.id },
                                label = { Text("${set.name} ($countLabel)") },
                                leadingIcon = when {
                                    set.isRecentAppsSet -> {
                                        { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    }
                                    set.id == activeSet.id -> {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    }
                                    else -> null
                                },
                                trailingIcon = if (isLeft || isRight || hasScenario) {
                                    {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (isLeft) {
                                                EdgeBadgePill("L")
                                            }
                                            if (isRight) {
                                                EdgeBadgePill("R")
                                            }
                                            if (hasScenario) {
                                                Icon(
                                                    Icons.Default.AutoAwesome,
                                                    contentDescription = "Auto-switch scenario assigned",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                } else null
                            )
                        }
                        AssistChip(
                            onClick = { showNewSetDialog = true },
                            label = { Text("New Set") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    // Set management actions (Rename / Duplicate / Delete — built-in Recent Apps set cannot be deleted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { showRenameSetDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rename")
                        }
                        if (!activeSet.isRecentAppsSet) {
                            TextButton(
                                onClick = {
                                    val copy = activeSet.copy(
                                        id = UUID.randomUUID().toString(),
                                        name = "${activeSet.name} Copy",
                                        triggerAppPackages = emptyList()
                                    )
                                    onUpdateSettings { it.copy(shortcutSets = it.normalized().shortcutSets + copy) }
                                    selectedSetId = copy.id
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Duplicate")
                            }
                            if (sets.count { !it.isRecentAppsSet } > 1) {
                                TextButton(
                                    onClick = {
                                        val remaining = sets.filterNot { it.id == activeSet.id }
                                        val fallbackId = remaining.first().id
                                        onUpdateSettings { current ->
                                            current.copy(
                                                shortcutSets = remaining,
                                                rightEdge = if (current.rightEdge.assignedSetId == activeSet.id) {
                                                    current.rightEdge.copy(assignedSetId = fallbackId)
                                                } else current.rightEdge,
                                                leftEdge = if (current.leftEdge.assignedSetId == activeSet.id) {
                                                    current.leftEdge.copy(assignedSetId = fallbackId)
                                                } else current.leftEdge
                                            )
                                        }
                                        selectedSetId = fallbackId
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Edge Assignment
                    Text("Use \"${activeSet.name}\" on:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val onRight = settings.rightEdge.assignedSetId == activeSet.id
                        val onLeft = settings.leftEdge.assignedSetId == activeSet.id
                        FilterChip(
                            selected = onRight,
                            onClick = {
                                onUpdateSettings { it.withEdge(it.rightEdge.copy(assignedSetId = activeSet.id)) }
                            },
                            label = { Text(if (settings.mirrorEdges) "Both Edges (Mirrored)" else "Right Edge") },
                            leadingIcon = if (onRight) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                        if (!settings.mirrorEdges) {
                            FilterChip(
                                selected = onLeft,
                                onClick = {
                                    onUpdateSettings { it.withEdge(it.leftEdge.copy(assignedSetId = activeSet.id)) }
                                },
                                label = { Text("Left Edge") },
                                leadingIcon = if (onLeft) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }

                    HorizontalDivider()

                    // Per-App Scenario Auto-Switching
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Auto-Switch Scenario Apps (${activeSet.triggerAppPackages.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showScenarioAppsDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text("Choose Apps")
                        }
                    }
                    if (activeSet.triggerAppPackages.isEmpty()) {
                        Text(
                            "Optional: Pick apps so the sidebar automatically switches to \"${activeSet.name}\" whenever you use them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val triggerNames = activeSet.triggerAppPackages.map { pkg ->
                            allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                        }
                        Text(
                            "Auto-activates in: ${triggerNames.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!permissions.usageStatsGranted && !permissions.accessibilityEnabled) {
                            FilledTonalButton(
                                onClick = { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                            ) {
                                Text("Grant Usage Access to Enable Auto-Switch")
                            }
                        }
                    }
                }
            }
        }

        // 2. RECENT APPS DYNAMIC SET CONFIG OR STATIC ITEMS EDITOR
        if (activeSet.isRecentAppsSet) {
            item(key = "recent_apps_set_config") {
                var liveRecents by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
                LaunchedEffect(activeSet.recentAppsCount, permissions.usageStatsGranted) {
                    liveRecents = withContext(Dispatchers.IO) {
                        InstalledAppsProvider.getRecentApps(context, activeSet.recentAppsCount)
                    }
                }
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Dynamic Recent Apps Set", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Automatically fills with your most recently used apps. Assign it to Left Edge, Right Edge, Pie Hover-Hold, or any App Scenario just like other Shortcut Sets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!permissions.usageStatsGranted) {
                            FilledTonalButton(
                                onClick = { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                            ) {
                                Text("Grant Usage Access Permission")
                            }
                        }
                        Text("Recent Apps Count (${activeSet.recentAppsCount})", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = activeSet.recentAppsCount.toFloat(),
                            onValueChange = { v ->
                                updateActiveSet { it.copy(recentAppsCount = v.roundToInt().coerceIn(2, 12)) }
                            },
                            valueRange = 2f..12f
                        )
                        if (liveRecents.isNotEmpty()) {
                            HorizontalDivider()
                            Text("Currently Detected", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            liveRecents.forEach { app ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppIconImage(packageName = app.packageName, label = app.label, size = 34.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(app.label, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ADD ITEMS TO ACTIVE SET
            val layoutEdge = when {
                settings.rightEdge.enabled && settings.rightEdge.assignedSetId == activeSet.id -> settings.rightEdge
                settings.leftEdge.enabled && settings.leftEdge.assignedSetId == activeSet.id -> settings.leftEdge
                settings.rightEdge.enabled -> settings.rightEdge
                else -> settings.leftEdge
            }
            val effectivePreviewLayout = previewLayoutOverride ?: layoutEdge.layoutStyle
            val layoutHint = when (effectivePreviewLayout) {
                SidebarLayoutStyle.GRID_PANEL -> "Grid Panel · ${layoutEdge.gridColumns.coerceIn(2, 6)} cols (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
                SidebarLayoutStyle.SLIM_DOCK -> "Slim Floating Dock (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
                SidebarLayoutStyle.RADIAL_PIE -> "Radial Pie Menu (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
            }

            item(key = "add_items_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Items in \"${activeSet.name}\"",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { performUndo() },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { performRedo() },
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Redo,
                                contentDescription = "Redo",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = { showAppPicker = true },
                            label = { Text("Add Apps") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        AssistChip(
                            onClick = { showToggleDialog = true },
                            label = { Text("Quick Toggle") },
                            leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        AssistChip(
                            onClick = { showSystemDialog = true },
                            label = { Text("System Action") },
                            leadingIcon = { Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                        AssistChip(
                            onClick = {
                                editingFolder = null
                                showFolderDialog = true
                            },
                            label = { Text("Folder") },
                            leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val modeLabels = listOf("Grid Panel", "Slim Dock", "Radial Pie")
                        SidebarLayoutStyle.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = effectivePreviewLayout == mode,
                                onClick = { previewLayoutOverride = mode },
                                shape = SegmentedButtonDefaults.itemShape(idx, SidebarLayoutStyle.entries.size)
                            ) {
                                Text(modeLabels[idx], maxLines = 1)
                            }
                        }
                    }
                    Text(
                        "$layoutHint · Long-press & drag any icon to reorder",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // WYSIWYG PANEL-MATCHED DRAG-AND-DROP LAYOUT EDITOR
            if (activeSet.items.isEmpty()) {
                item(key = "empty_items") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No shortcuts in \"${activeSet.name}\" yet.\nUse the buttons above to add apps, toggles, or actions.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                item(key = "panel_layout_editor_${activeSet.id}_$effectivePreviewLayout") {
                    PanelLayoutShortcutEditor(
                        items = activeSet.items,
                        layoutStyle = effectivePreviewLayout,
                        side = layoutEdge.side,
                        gridColumns = layoutEdge.gridColumns.coerceIn(2, 6),
                        onDragStartSnapshot = { snapshot -> pushUndoSnapshot(snapshot) },
                        onReorder = { from, to ->
                            updateActiveSet { set ->
                                if (from !in set.items.indices || to !in set.items.indices || from == to) {
                                    set
                                } else {
                                    val mutable = set.items.toMutableList()
                                    val moved = mutable.removeAt(from)
                                    mutable.add(to, moved)
                                    set.copy(items = mutable)
                                }
                            }
                        },
                        onRemove = { item ->
                            updateItemsWithHistory { list -> list.filterNot { it.id == item.id } }
                        },
                        onEditFolder = { folder ->
                            editingFolder = folder
                            showFolderDialog = true
                        }
                    )
                }
            }
        }
    }

    // Dialog: New Shortcut Set
    if (showNewSetDialog) {
        SetNameDialog(
            title = "New Shortcut Set",
            initialName = "",
            placeholder = "e.g. Work, Gaming, Media",
            onDismiss = { showNewSetDialog = false },
            onConfirm = { name ->
                val newSet = ShortcutSet(id = UUID.randomUUID().toString(), name = name)
                onUpdateSettings { it.copy(shortcutSets = it.normalized().shortcutSets + newSet) }
                selectedSetId = newSet.id
                showNewSetDialog = false
            }
        )
    }

    // Dialog: Rename Shortcut Set
    if (showRenameSetDialog) {
        SetNameDialog(
            title = "Rename Shortcut Set",
            initialName = activeSet.name,
            placeholder = "Set name",
            onDismiss = { showRenameSetDialog = false },
            onConfirm = { newName ->
                updateActiveSet { it.copy(name = newName) }
                showRenameSetDialog = false
            }
        )
    }

    // Tall Dialog: Scenario Auto-Switch Apps Picker
    if (showScenarioAppsDialog) {
        MultiAppPickerDialog(
            title = "Auto-Switch Apps · ${activeSet.name}",
            subtitle = "Opening the sidebar while using any checked app switches to this set.",
            apps = allApps,
            initialSelectedPackages = activeSet.triggerAppPackages,
            onDismiss = { showScenarioAppsDialog = false },
            onSave = { selectedPkgs ->
                updateActiveSet { it.copy(triggerAppPackages = selectedPkgs) }
                showScenarioAppsDialog = false
            }
        )
    }

    // Tall Dialog: Multi-Select Add / Remove Apps
    if (showAppPicker) {
        val existingAppPackages = activeSet.items
            .filterIsInstance<ShortcutItem.AppShortcut>()
            .map { it.packageName }
        MultiAppPickerDialog(
            title = "Select Apps · ${activeSet.name}",
            subtitle = "Check or uncheck multiple apps at once. Your existing order, folders, and toggles are preserved.",
            apps = allApps,
            initialSelectedPackages = existingAppPackages,
            onDismiss = { showAppPicker = false },
            onSave = { selectedPkgs ->
                val selectedSet = selectedPkgs.toSet()
                updateItemsWithHistory { currentItems ->
                    val kept = currentItems.filter { item ->
                        item !is ShortcutItem.AppShortcut || item.packageName in selectedSet
                    }
                    val alreadyPresent = kept
                        .filterIsInstance<ShortcutItem.AppShortcut>()
                        .map { it.packageName }
                        .toSet()
                    val newlyAdded = selectedPkgs
                        .filter { it !in alreadyPresent }
                        .mapNotNull { pkg ->
                            allApps.firstOrNull { it.packageName == pkg }?.let { app ->
                                ShortcutItem.AppShortcut(
                                    id = UUID.randomUUID().toString(),
                                    packageName = app.packageName,
                                    label = app.label
                                )
                            }
                        }
                    kept + newlyAdded
                }
                showAppPicker = false
            }
        )
    }

    // Tall Dialog: Folder Editor with Drag-and-Drop App Ordering
    if (showFolderDialog) {
        FolderEditorDialog(
            existing = editingFolder,
            apps = allApps,
            onDismiss = {
                showFolderDialog = false
                editingFolder = null
            },
            onSave = { folder ->
                updateItemsWithHistory { currentItems ->
                    if (editingFolder != null) {
                        currentItems.map { if (it.id == folder.id) folder else it }
                    } else {
                        currentItems + folder
                    }
                }
                showFolderDialog = false
                editingFolder = null
            }
        )
    }

    // Dialog: Add Quick Toggle (searchable with clear X button & redesigned vector icons)
    if (showToggleDialog) {
        var toggleQuery by remember { mutableStateOf("") }
        val filteredToggles = remember(toggleQuery) {
            if (toggleQuery.isBlank()) QuickToggleType.entries
            else QuickToggleType.entries.filter { it.displayName.contains(toggleQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showToggleDialog = false },
            title = { Text("Add Quick Toggle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = toggleQuery,
                        onValueChange = { toggleQuery = it },
                        placeholder = { Text("Search quick toggles...") },
                        singleLine = true,
                        trailingIcon = if (toggleQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { toggleQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredToggles) { toggle ->
                            val previewItem = ShortcutItem.QuickToggleShortcut(id = "prev_${toggle.name}", toggleType = toggle)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val item = ShortcutItem.QuickToggleShortcut(
                                            id = UUID.randomUUID().toString(),
                                            toggleType = toggle
                                        )
                                        updateItemsWithHistory { it + item }
                                        showToggleDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShortcutItemIcon(item = previewItem, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(toggle.displayName, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showToggleDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Add System Action (searchable with clear X button & redesigned vector icons)
    if (showSystemDialog) {
        var actionQuery by remember { mutableStateOf("") }
        val filteredActions = remember(actionQuery) {
            if (actionQuery.isBlank()) SystemActionType.entries
            else SystemActionType.entries.filter { it.displayName.contains(actionQuery, ignoreCase = true) }
        }
        AlertDialog(
            onDismissRequest = { showSystemDialog = false },
            title = { Text("Add System Action") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Uses optional Accessibility Actions (screen reading is disabled).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = actionQuery,
                        onValueChange = { actionQuery = it },
                        placeholder = { Text("Search system actions...") },
                        singleLine = true,
                        trailingIcon = if (actionQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { actionQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredActions) { action ->
                            val previewItem = ShortcutItem.SystemActionShortcut(id = "prev_${action.name}", actionType = action)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val item = ShortcutItem.SystemActionShortcut(
                                            id = UUID.randomUUID().toString(),
                                            actionType = action
                                        )
                                        updateItemsWithHistory { it + item }
                                        showSystemDialog = false
                                    }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ShortcutItemIcon(item = previewItem, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(action.displayName, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSystemDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun EdgeBadgePill(letter: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    ) {
        Text(
            text = letter,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
fun ShortcutItemIcon(item: ShortcutItem, size: Dp = 40.dp) {
    val context = LocalContext.current
    val bitmap: ImageBitmap? = remember(item) {
        runCatching {
            ShortcutIconFactory.getDrawable(context, item, 96)
                .toBitmap(96, 96)
                .asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = item.label,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(modifier = Modifier.size(size))
    }
}

@Composable
fun AppIconImage(packageName: String, label: String, size: Dp = 36.dp) {
    val context = LocalContext.current
    val bitmap: ImageBitmap? = remember(packageName) {
        runCatching {
            InstalledAppsProvider.getAppIcon(context, packageName)
                ?.toBitmap(96, 96)
                ?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(8.dp))
        )
    } else {
        Box(modifier = Modifier.size(size))
    }
}

@Composable
private fun SetNameDialog(
    title: String,
    initialName: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            FilledTonalButton(
                enabled = name.trim().isNotEmpty(),
                onClick = { onConfirm(name.trim()) }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AppPickerDialog(
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSelect: (InstalledAppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Choose an App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(app) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(packageName = app.packageName, label = app.label, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider()
                    }
                }
                // Compact bottom bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiAppPickerDialog(
    title: String,
    subtitle: String,
    apps: List<InstalledAppInfo>,
    initialSelectedPackages: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>().apply { addAll(initialSelectedPackages) } }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = selected.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selected.remove(app.packageName)
                                    else selected.add(app.packageName)
                                }
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) {
                                        if (!selected.contains(app.packageName)) selected.add(app.packageName)
                                    } else {
                                        selected.remove(app.packageName)
                                    }
                                }
                            )
                            AppIconImage(packageName = app.packageName, label = app.label, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                // Compact bottom Cancel / Save bar
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onSave(selected.toList()) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Save (${selected.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderEditorDialog(
    existing: ShortcutItem.FolderShortcut?,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (ShortcutItem.FolderShortcut) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 48.dp.toPx() }

    var name by remember { mutableStateOf(existing?.label ?: "My Folder") }
    var query by remember { mutableStateOf("") }
    var tabIndex by remember { mutableIntStateOf(if (existing?.items?.isNotEmpty() == true) 0 else 1) }

    val selectedPackages = remember {
        mutableStateListOf<String>().apply {
            existing?.items?.filterIsInstance<ShortcutItem.AppShortcut>()?.forEach { add(it.packageName) }
        }
    }

    var dragIdx by remember { mutableIntStateOf(-1) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    if (existing == null) "New Folder" else "Edit Folder",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))

                // Toggle between "Order Selected Apps (drag)" and "Add / Remove Apps"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        label = { Text("Order (${selectedPackages.size})") }
                    )
                    FilterChip(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        label = { Text("Add / Remove Apps") }
                    )
                }

                Spacer(Modifier.height(6.dp))

                if (tabIndex == 0) {
                    if (selectedPackages.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("No apps in this folder yet. Switch to \"Add / Remove Apps\".", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Text(
                            "Drag ☰ to reorder apps inside this folder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            itemsIndexed(selectedPackages, key = { _, pkg -> pkg }) { index, pkg ->
                                val app = apps.firstOrNull { it.packageName == pkg }
                                val label = app?.label ?: pkg
                                val isDragging = dragIdx == index
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 1f else 0f)
                                        .graphicsLayer { translationY = if (isDragging) dragDy else 0f }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .pointerInput(pkg) {
                                                detectDragGestures(
                                                    onDragStart = {
                                                        val cur = selectedPackages.indexOf(pkg)
                                                        if (cur >= 0) {
                                                            dragIdx = cur
                                                            dragDy = 0f
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        }
                                                    },
                                                    onDragEnd = { dragIdx = -1; dragDy = 0f },
                                                    onDragCancel = { dragIdx = -1; dragDy = 0f },
                                                    onDrag = { change, amt ->
                                                        change.consume()
                                                        if (dragIdx < 0) return@detectDragGestures
                                                        dragDy += amt.y
                                                        if (dragDy > rowHeightPx * 0.65f && dragIdx < selectedPackages.lastIndex) {
                                                            val moved = selectedPackages.removeAt(dragIdx)
                                                            selectedPackages.add(dragIdx + 1, moved)
                                                            dragIdx += 1
                                                            dragDy -= rowHeightPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        } else if (dragDy < -rowHeightPx * 0.65f && dragIdx > 0) {
                                                            val moved = selectedPackages.removeAt(dragIdx)
                                                            selectedPackages.add(dragIdx - 1, moved)
                                                            dragIdx -= 1
                                                            dragDy += rowHeightPx
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.DragHandle, contentDescription = "Drag", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    AppIconImage(packageName = pkg, label = label, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { selectedPackages.remove(pkg) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove")
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search apps...") },
                        singleLine = true,
                        trailingIcon = if (query.isNotEmpty()) {
                            {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                                }
                            }
                        } else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = selectedPackages.contains(app.packageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedPackages.remove(app.packageName)
                                        else selectedPackages.add(app.packageName)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedPackages.contains(app.packageName)) selectedPackages.add(app.packageName)
                                        } else {
                                            selectedPackages.remove(app.packageName)
                                        }
                                    }
                                )
                                AppIconImage(packageName = app.packageName, label = app.label, size = 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Compact bottom Cancel / Save bar
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text("Cancel")
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = {
                            val chosen = selectedPackages.mapNotNull { pkg ->
                                apps.find { it.packageName == pkg }?.let { app ->
                                    ShortcutItem.AppShortcut(
                                        id = UUID.randomUUID().toString(),
                                        packageName = app.packageName,
                                        label = app.label
                                    )
                                }
                            }
                            onSave(
                                ShortcutItem.FolderShortcut(
                                    id = existing?.id ?: UUID.randomUUID().toString(),
                                    label = name.trim().ifEmpty { "Folder" },
                                    items = chosen
                                )
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Save (${selectedPackages.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelLayoutShortcutEditor(
    items: List<ShortcutItem>,
    layoutStyle: SidebarLayoutStyle,
    side: EdgeSide,
    gridColumns: Int,
    onDragStartSnapshot: (List<ShortcutItem>) -> Unit = {},
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemove: (ShortcutItem) -> Unit,
    onEditFolder: (ShortcutItem.FolderShortcut) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val latestItems by rememberUpdatedState(items)
    val itemBounds = remember { mutableMapOf<String, Rect>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    fun beginDrag(itemId: String) {
        onDragStartSnapshot(latestItems.toList())
        draggingId = itemId
        dragOffset = Offset.Zero
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // Clean up stale bounds whenever items change
    LaunchedEffect(items) {
        val validIds = items.map { it.id }.toSet()
        itemBounds.keys.retainAll(validIds)
    }

    fun handleDragMove(itemId: String, delta: Offset) {
        dragOffset += delta
        val fromIdx = latestItems.indexOfFirst { it.id == itemId }
        val fromRect = itemBounds[itemId] ?: return
        if (fromIdx < 0) return

        val draggedCenter = fromRect.center + dragOffset
        var bestIdx = -1
        var bestDist = Float.MAX_VALUE
        latestItems.forEachIndexed { idx, candidate ->
            if (candidate.id == itemId) return@forEachIndexed
            val rect = itemBounds[candidate.id] ?: return@forEachIndexed
            if (rect.contains(draggedCenter)) {
                val dx = draggedCenter.x - rect.center.x
                val dy = draggedCenter.y - rect.center.y
                val d = dx * dx + dy * dy
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = idx
                }
            }
        }
        if (bestIdx >= 0 && bestIdx != fromIdx) {
            val targetRect = itemBounds[latestItems[bestIdx].id]
            if (targetRect != null) {
                dragOffset += (fromRect.center - targetRect.center)
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onReorder(fromIdx, bestIdx)
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        when (layoutStyle) {
            SidebarLayoutStyle.GRID_PANEL -> {
                val cols = gridColumns.coerceIn(2, 6)
                val rows = items.chunked(cols)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = if (side == EdgeSide.RIGHT) Alignment.End else Alignment.Start
                ) {
                    rows.forEach { rowItems ->
                        val displayRow = if (side == EdgeSide.RIGHT) rowItems.reversed() else rowItems
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (side == EdgeSide.RIGHT) {
                                Arrangement.spacedBy(8.dp, Alignment.End)
                            } else {
                                Arrangement.spacedBy(8.dp, Alignment.Start)
                            }
                        ) {
                            // Keep column alignment exact even on partial last row
                            val missing = cols - displayRow.size
                            if (side == EdgeSide.RIGHT && missing > 0) {
                                repeat(missing) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                            displayRow.forEach { item ->
                                ShortcutDraggableTile(
                                    item = item,
                                    isDragging = draggingId == item.id,
                                    dragOffset = if (draggingId == item.id) dragOffset else Offset.Zero,
                                    showLabel = true,
                                    circular = false,
                                    modifier = Modifier.weight(1f),
                                    onPositioned = { rect -> itemBounds[item.id] = rect },
                                    onDragStart = { beginDrag(item.id) },
                                    onDrag = { delta -> handleDragMove(item.id, delta) },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                    },
                                    onRemove = { onRemove(item) },
                                    onClick = {
                                        if (item is ShortcutItem.FolderShortcut) onEditFolder(item)
                                    }
                                )
                            }
                            if (side == EdgeSide.LEFT && missing > 0) {
                                repeat(missing) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            SidebarLayoutStyle.SLIM_DOCK -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    contentAlignment = if (side == EdgeSide.RIGHT) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(22.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        items.forEach { item ->
                            ShortcutDraggableTile(
                                item = item,
                                isDragging = draggingId == item.id,
                                dragOffset = if (draggingId == item.id) dragOffset else Offset.Zero,
                                showLabel = false,
                                circular = false,
                                modifier = Modifier.width(68.dp),
                                onPositioned = { rect -> itemBounds[item.id] = rect },
                                onDragStart = { beginDrag(item.id) },
                                onDrag = { delta -> handleDragMove(item.id, delta) },
                                onDragEnd = {
                                    draggingId = null
                                    dragOffset = Offset.Zero
                                },
                                onRemove = { onRemove(item) },
                                onClick = {
                                    if (item is ShortcutItem.FolderShortcut) onEditFolder(item)
                                }
                            )
                        }
                    }
                }
            }

            SidebarLayoutStyle.RADIAL_PIE -> {
                val innerArcItems = items.take(7)
                val overflowItems = items.drop(7)
                val density = LocalDensity.current

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                    ) {
                        val widthPx = with(density) { maxWidth.toPx() }
                        val heightPx = with(density) { maxHeight.toPx() }
                        val nodeSizeDp = 68.dp
                        val nodeSizePx = with(density) { nodeSizeDp.toPx() }
                        val anchorX = if (side == EdgeSide.RIGHT) widthPx else 0f
                        val anchorY = heightPx / 2f
                        val radiusPx = (minOf(widthPx * 0.62f, heightPx * 0.43f)).coerceAtLeast(nodeSizePx * 1.35f)
                        val startDeg = if (side == EdgeSide.RIGHT) 252.0 else -72.0
                        val endDeg = if (side == EdgeSide.RIGHT) 108.0 else 72.0

                        innerArcItems.forEachIndexed { idx, item ->
                            val frac = if (innerArcItems.size == 1) 0.5 else idx.toDouble() / (innerArcItems.size - 1).toDouble()
                            val rad = Math.toRadians(startDeg + (endDeg - startDeg) * frac)
                            val cx = anchorX + (radiusPx * cos(rad)).toFloat()
                            val cy = anchorY + (radiusPx * sin(rad)).toFloat()
                            val leftPx = (cx - nodeSizePx / 2f).coerceIn(0f, (widthPx - nodeSizePx).coerceAtLeast(0f))
                            val topPx = (cy - nodeSizePx / 2f).coerceIn(0f, (heightPx - nodeSizePx).coerceAtLeast(0f))

                            ShortcutDraggableTile(
                                item = item,
                                isDragging = draggingId == item.id,
                                dragOffset = if (draggingId == item.id) dragOffset else Offset.Zero,
                                showLabel = false,
                                circular = true,
                                modifier = Modifier
                                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                                    .size(nodeSizeDp),
                                onPositioned = { rect -> itemBounds[item.id] = rect },
                                onDragStart = { beginDrag(item.id) },
                                onDrag = { delta -> handleDragMove(item.id, delta) },
                                onDragEnd = {
                                    draggingId = null
                                    dragOffset = Offset.Zero
                                },
                                onRemove = { onRemove(item) },
                                onClick = {
                                    if (item is ShortcutItem.FolderShortcut) onEditFolder(item)
                                }
                            )
                        }
                    }

                    if (overflowItems.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            "Outer Ring (${overflowItems.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            overflowItems.forEach { item ->
                                ShortcutDraggableTile(
                                    item = item,
                                    isDragging = draggingId == item.id,
                                    dragOffset = if (draggingId == item.id) dragOffset else Offset.Zero,
                                    showLabel = false,
                                    circular = true,
                                    modifier = Modifier.size(64.dp),
                                    onPositioned = { rect -> itemBounds[item.id] = rect },
                                    onDragStart = { beginDrag(item.id) },
                                    onDrag = { delta -> handleDragMove(item.id, delta) },
                                    onDragEnd = {
                                        draggingId = null
                                        dragOffset = Offset.Zero
                                    },
                                    onRemove = { onRemove(item) },
                                    onClick = {
                                        if (item is ShortcutItem.FolderShortcut) onEditFolder(item)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutDraggableTile(
    item: ShortcutItem,
    isDragging: Boolean,
    dragOffset: Offset,
    showLabel: Boolean,
    circular: Boolean,
    modifier: Modifier = Modifier,
    onPositioned: (Rect) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(14.dp)
    val animScope = rememberCoroutineScope()
    var lastLayoutCenter by remember(item.id) { mutableStateOf<Offset?>(null) }
    val swapAnimOffset = remember(item.id) { Animatable(Offset.Zero, Offset.VectorConverter) }

    // Outer unclipped Box holds the tile surface (inset) + solid delete badge on the outer top-right rim
    Box(
        modifier = modifier
            .zIndex(if (isDragging) 10f else 0f)
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInRoot()
                if (!isDragging) {
                    onPositioned(bounds)
                    val prev = lastLayoutCenter
                    val curr = bounds.center
                    if (prev != null && (prev - curr).getDistance() > 2f) {
                        val delta = prev - curr
                        animScope.launch {
                            swapAnimOffset.snapTo(swapAnimOffset.value + delta)
                            swapAnimOffset.animateTo(
                                targetValue = Offset.Zero,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    }
                    lastLayoutCenter = curr
                } else {
                    lastLayoutCenter = bounds.center
                }
            }
            .graphicsLayer {
                translationX = if (isDragging) dragOffset.x else swapAnimOffset.value.x
                translationY = if (isDragging) dragOffset.y else swapAnimOffset.value.y
                scaleX = if (isDragging) 1.08f else 1f
                scaleY = if (isDragging) 1.08f else 1f
            }
    ) {
        // Inner clipped tile surface (inset by 4dp so the outer delete badge is never clipped or crowded on the icon)
        Box(
            modifier = (if (circular) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(4.dp)
                .clip(shape)
                .background(
                    if (isDragging) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    width = if (isDragging) 2.dp else 1.dp,
                    color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    shape = shape
                )
                .pointerInput(item.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { onDragStart() },
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, amount ->
                            change.consume()
                            onDrag(amount)
                        }
                    )
                }
                .clickable(enabled = item is ShortcutItem.FolderShortcut) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = if (circular) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = if (showLabel) 10.dp else 8.dp)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ShortcutItemIcon(item = item, size = if (circular) 38.dp else 40.dp)
                if (showLabel) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Solid, unclipped delete X badge sitting cleanly on the outer top-right rim
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                .clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove ${item.label}",
                tint = MaterialTheme.colorScheme.onError,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

