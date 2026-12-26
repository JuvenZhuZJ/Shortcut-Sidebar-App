package com.juvenzhu.shortcutsidebar.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateOffsetAsState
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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

    var selectedSetId by rememberSaveable {
        mutableStateOf(
            if (sets.any { it.id == settings.rightEdge.assignedSetId }) settings.rightEdge.assignedSetId
            else sets.first().id
        )
    }
    LaunchedEffect(sets) {
        if (sets.none { it.id == selectedSetId }) {
            selectedSetId = sets.first().id
        }
    }
    val activeSet = sets.firstOrNull { it.id == selectedSetId } ?: sets.first()
    var previewLayoutOverride by remember(activeSet.id) { mutableStateOf<SidebarLayoutStyle?>(null) }
    val layoutEdge = when {
        settings.rightEdge.enabled && settings.rightEdge.assignedSetId == activeSet.id -> settings.rightEdge
        settings.leftEdge.enabled && settings.leftEdge.assignedSetId == activeSet.id -> settings.leftEdge
        settings.rightEdge.enabled -> settings.rightEdge
        else -> settings.leftEdge
    }
    val effectivePreviewLayout = previewLayoutOverride ?: layoutEdge.layoutStyle

    // Independent Undo / Redo history per layout mode (Grid Panel, Slim Dock, Radial Pie), capped at 30 entries each
    val undoStacksByMode = remember(activeSet.id) {
        SidebarLayoutStyle.entries.associateWith { mutableStateListOf<List<ShortcutItem>>() }
    }
    val redoStacksByMode = remember(activeSet.id) {
        SidebarLayoutStyle.entries.associateWith { mutableStateListOf<List<ShortcutItem>>() }
    }
    val undoStack = undoStacksByMode.getValue(effectivePreviewLayout)
    val redoStack = redoStacksByMode.getValue(effectivePreviewLayout)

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
        // UNIFIED ACTIVE SET CARD: Title Dropdown Switcher + Foldable Manage + Editor
        item(key = "unified_set_editor_${activeSet.id}") {
            var setDropdownExpanded by remember { mutableStateOf(false) }
            var manageExpanded by rememberSaveable { mutableStateOf(false) }
            val activeOnLeft = settings.leftEdge.assignedSetId == activeSet.id
            val activeOnRight = settings.rightEdge.assignedSetId == activeSet.id
            val activeOnLeftHover = settings.leftEdge.radialHoverSwitchSetId == activeSet.id
            val activeOnRightHover = settings.rightEdge.radialHoverSwitchSetId == activeSet.id
            val activeHasScenario = activeSet.triggerAppPackages.isNotEmpty()
            val activeCount = if (activeSet.isRecentAppsSet) activeSet.recentAppsCount else activeSet.items.size
            val layoutHint = when (effectivePreviewLayout) {
                SidebarLayoutStyle.GRID_PANEL -> "Grid Panel · ${layoutEdge.gridColumns.coerceIn(2, 6)} cols (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
                SidebarLayoutStyle.SLIM_DOCK -> "Slim Floating Dock (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
                SidebarLayoutStyle.RADIAL_PIE -> "Radial Pie Menu (${if (layoutEdge.side == EdgeSide.RIGHT) "Right" else "Left"} Edge)"
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // TITLE DROPDOWN SWITCHER + MANAGE TOGGLE
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { setDropdownExpanded = true }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "SHORTCUT SET · TAP TO SWITCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = activeSet.name,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "$activeCount",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ExpandMore,
                                        contentDescription = "Switch Shortcut Set",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (activeOnLeft || activeOnRight || activeOnLeftHover || activeOnRightHover || activeHasScenario) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (activeOnLeft) EdgeBadgePill("L")
                                        if (activeOnRight) EdgeBadgePill("R")
                                        if (activeOnLeftHover) EdgeBadgePill("HL")
                                        if (activeOnRightHover) EdgeBadgePill("HR")
                                        if (activeHasScenario) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = "Auto-switch scenario assigned",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            androidx.compose.material3.DropdownMenu(
                                expanded = setDropdownExpanded,
                                onDismissRequest = { setDropdownExpanded = false }
                            ) {
                                sets.forEach { set ->
                                    val isLeft = settings.leftEdge.assignedSetId == set.id
                                    val isRight = settings.rightEdge.assignedSetId == set.id
                                    val isLeftHover = settings.leftEdge.radialHoverSwitchSetId == set.id
                                    val isRightHover = settings.rightEdge.radialHoverSwitchSetId == set.id
                                    val hasScenario = set.triggerAppPackages.isNotEmpty()
                                    val countLabel = if (set.isRecentAppsSet) set.recentAppsCount else set.items.size
                                    androidx.compose.material3.DropdownMenuItem(
                                        text = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "${set.name} ($countLabel)",
                                                    fontWeight = if (set.id == activeSet.id) FontWeight.Bold else FontWeight.Normal
                                                )
                                                if (isLeft) EdgeBadgePill("L")
                                                if (isRight) EdgeBadgePill("R")
                                                if (isLeftHover) EdgeBadgePill("HL")
                                                if (isRightHover) EdgeBadgePill("HR")
                                                if (hasScenario) {
                                                    Icon(
                                                        Icons.Default.AutoAwesome,
                                                        contentDescription = "Scenario",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        },
                                        leadingIcon = when {
                                            set.isRecentAppsSet -> {
                                                { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                            }
                                            set.id == activeSet.id -> {
                                                { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) }
                                            }
                                            else -> null
                                        },
                                        onClick = {
                                            selectedSetId = set.id
                                            setDropdownExpanded = false
                                        }
                                    )
                                }
                                HorizontalDivider()
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text("New Shortcut Set", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) },
                                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        setDropdownExpanded = false
                                        showNewSetDialog = true
                                    }
                                )
                            }
                        }

                        // Compact Manage fold/unfold toggle
                        TextButton(
                            onClick = { manageExpanded = !manageExpanded },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(if (manageExpanded) "Less" else "Manage")
                            Icon(
                                imageVector = if (manageExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (manageExpanded) "Hide set management" else "Show set management",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // FOLDABLE MANAGE SECTION (Rename / Duplicate / Delete + Auto-Switch Scenarios)
                    AnimatedVisibility(visible = manageExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "L / R = Edge · HL / HR = Hover-Hold · ✦ = Scenario",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Auto-Switch Scenario (${activeSet.triggerAppPackages.size})",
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

                    // BODY: RECENT APPS CONFIG OR REGULAR SHORTCUT SET EDITOR
                    if (activeSet.isRecentAppsSet) {
                        var liveRecents by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
                        LaunchedEffect(activeSet.recentAppsCount, permissions.usageStatsGranted) {
                            liveRecents = withContext(Dispatchers.IO) {
                                InstalledAppsProvider.getRecentApps(context, activeSet.recentAppsCount)
                            }
                        }
                        HorizontalDivider()
                        Text(
                            "Automatically fills with your most recently used apps. Assign it to Left Edge, Right Edge, Hover-Hold, or any App Scenario just like other Shortcut Sets.",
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
                    } else {
                        // Add items action row grouped directly under the heading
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

                        HorizontalDivider()

                        // 3-way preview mode switcher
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

                        // Layout hint + circular Undo/Redo buttons right above the app order card
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "$layoutHint · Long-press & drag to reorder",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalIconButton(
                                onClick = { performUndo() },
                                enabled = undoStack.isNotEmpty(),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = "Undo",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { performRedo() },
                                enabled = redoStack.isNotEmpty(),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Redo,
                                    contentDescription = "Redo",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // WYSIWYG PANEL-MATCHED DRAG-AND-DROP LAYOUT EDITOR
                        if (activeSet.items.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No shortcuts in \"${activeSet.name}\" yet.\nUse the buttons above to add apps, toggles, or actions.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            key(activeSet.id, effectivePreviewLayout) {
                                PanelLayoutShortcutEditor(
                                    items = activeSet.items,
                                    layoutStyle = effectivePreviewLayout,
                                    side = layoutEdge.side,
                                    gridColumns = layoutEdge.gridColumns.coerceIn(2, 6),
                                    onCommitOrder = { before, after ->
                                        if (before != after) {
                                            pushUndoSnapshot(before)
                                            updateActiveSet { it.copy(items = after) }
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

    // Tall Dialog: Multi-Select Quick Toggles (same size as Add Apps menu)
    if (showToggleDialog) {
        val initialToggles = remember(activeSet.items) {
            activeSet.items
                .filterIsInstance<ShortcutItem.QuickToggleShortcut>()
                .map { it.toggleType }
        }
        var toggleQuery by remember { mutableStateOf("") }
        val selectedToggles = remember { mutableStateListOf<QuickToggleType>().apply { addAll(initialToggles) } }
        val filteredToggles = remember(toggleQuery) {
            if (toggleQuery.isBlank()) QuickToggleType.entries
            else QuickToggleType.entries.filter { it.displayName.contains(toggleQuery, ignoreCase = true) }
        }
        Dialog(
            onDismissRequest = { showToggleDialog = false },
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
                        "Quick Toggles · ${activeSet.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Check or uncheck multiple quick toggles at once. Existing order and other shortcuts are preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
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
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredToggles, key = { it.name }) { toggle ->
                            val checked = selectedToggles.contains(toggle)
                            val previewItem = ShortcutItem.QuickToggleShortcut(id = "prev_${toggle.name}", toggleType = toggle)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedToggles.remove(toggle)
                                        else selectedToggles.add(toggle)
                                    }
                                    .padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedToggles.contains(toggle)) selectedToggles.add(toggle)
                                        } else {
                                            selectedToggles.remove(toggle)
                                        }
                                    }
                                )
                                ShortcutItemIcon(item = previewItem, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(toggle.displayName, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showToggleDialog = false },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel")
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                val chosenSet = selectedToggles.toSet()
                                updateItemsWithHistory { currentItems ->
                                    val kept = currentItems.filter { item ->
                                        item !is ShortcutItem.QuickToggleShortcut || item.toggleType in chosenSet
                                    }
                                    val alreadyPresent = kept
                                        .filterIsInstance<ShortcutItem.QuickToggleShortcut>()
                                        .map { it.toggleType }
                                        .toSet()
                                    val newlyAdded = selectedToggles
                                        .filter { it !in alreadyPresent }
                                        .map { toggle ->
                                            ShortcutItem.QuickToggleShortcut(
                                                id = UUID.randomUUID().toString(),
                                                toggleType = toggle
                                            )
                                        }
                                    kept + newlyAdded
                                }
                                showToggleDialog = false
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text("Save (${selectedToggles.size})")
                        }
                    }
                }
            }
        }
    }

    // Tall Dialog: Multi-Select System Actions (same size as Add Apps menu)
    if (showSystemDialog) {
        val initialActions = remember(activeSet.items) {
            activeSet.items
                .filterIsInstance<ShortcutItem.SystemActionShortcut>()
                .map { it.actionType }
        }
        var actionQuery by remember { mutableStateOf("") }
        val selectedActions = remember { mutableStateListOf<SystemActionType>().apply { addAll(initialActions) } }
        val filteredActions = remember(actionQuery) {
            if (actionQuery.isBlank()) SystemActionType.entries
            else SystemActionType.entries.filter { it.displayName.contains(actionQuery, ignoreCase = true) }
        }
        Dialog(
            onDismissRequest = { showSystemDialog = false },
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
                        "System Actions · ${activeSet.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Uses optional Accessibility Actions (screen reading is disabled). Check multiple actions at once.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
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
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(filteredActions, key = { it.name }) { action ->
                            val checked = selectedActions.contains(action)
                            val previewItem = ShortcutItem.SystemActionShortcut(id = "prev_${action.name}", actionType = action)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedActions.remove(action)
                                        else selectedActions.add(action)
                                    }
                                    .padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked) {
                                            if (!selectedActions.contains(action)) selectedActions.add(action)
                                        } else {
                                            selectedActions.remove(action)
                                        }
                                    }
                                )
                                ShortcutItemIcon(item = previewItem, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(action.displayName, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showSystemDialog = false },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text("Cancel")
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                val chosenSet = selectedActions.toSet()
                                updateItemsWithHistory { currentItems ->
                                    val kept = currentItems.filter { item ->
                                        item !is ShortcutItem.SystemActionShortcut || item.actionType in chosenSet
                                    }
                                    val alreadyPresent = kept
                                        .filterIsInstance<ShortcutItem.SystemActionShortcut>()
                                        .map { it.actionType }
                                        .toSet()
                                    val newlyAdded = selectedActions
                                        .filter { it !in alreadyPresent }
                                        .map { action ->
                                            ShortcutItem.SystemActionShortcut(
                                                id = UUID.randomUUID().toString(),
                                                actionType = action
                                            )
                                        }
                                    kept + newlyAdded
                                }
                                showSystemDialog = false
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text("Save (${selectedActions.size})")
                        }
                    }
                }
            }
        }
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

private data class ShortcutSlotSpec(
    val topLeft: Offset,
    val widthDp: Dp,
    val heightDp: Dp,
    val widthPx: Float,
    val heightPx: Float,
    val showLabel: Boolean,
    val circular: Boolean
)

@Composable
private fun PanelLayoutShortcutEditor(
    items: List<ShortcutItem>,
    layoutStyle: SidebarLayoutStyle,
    side: EdgeSide,
    gridColumns: Int,
    onCommitOrder: (before: List<ShortcutItem>, after: List<ShortcutItem>) -> Unit,
    onRemove: (ShortcutItem) -> Unit,
    onEditFolder: (ShortcutItem.FolderShortcut) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Synchronous local working list during drag so 120Hz touch frames never wait on async DataStore writes
    var localItems by remember { mutableStateOf(items) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragStartSnapshot by remember { mutableStateOf<List<ShortcutItem>?>(null) }
    var dragPosition by remember { mutableStateOf(Offset.Zero) }
    var lastReleasePosition by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(items, draggingId) {
        if (draggingId == null) {
            localItems = items
        }
    }

    // Cancel any active drag if the user switches layout mode
    LaunchedEffect(layoutStyle) {
        draggingId = null
        dragStartSnapshot = null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val gapDp = 8.dp
            val gapPx = with(density) { gapDp.toPx() }

            // Compute deterministic container-local slot coordinates for every item (independent of scroll!)
            val slots: List<ShortcutSlotSpec>
            val containerHeightDp: Dp
            var dockBgLeftPx = 0f
            var dockBgWidthDp = 0.dp
            var dockBgHeightDp = 0.dp
            var pieOverflowHeaderTopDp: Dp? = null

            when (layoutStyle) {
                SidebarLayoutStyle.GRID_PANEL -> {
                    val cols = gridColumns.coerceIn(2, 6)
                    val cellWidthPx = ((widthPx - gapPx * (cols - 1)) / cols).coerceAtLeast(1f)
                    val cellWidthDp = with(density) { cellWidthPx.toDp() }
                    val cellHeightDp = 90.dp
                    val cellHeightPx = with(density) { cellHeightDp.toPx() }
                    val rows = ((localItems.size + cols - 1) / cols).coerceAtLeast(1)
                    containerHeightDp = cellHeightDp * rows + gapDp * (rows - 1)
                    slots = List(localItems.size) { idx ->
                        val row = idx / cols
                        val col = if (side == EdgeSide.RIGHT) (cols - 1 - (idx % cols)) else (idx % cols)
                        ShortcutSlotSpec(
                            topLeft = Offset(
                                x = col * (cellWidthPx + gapPx),
                                y = row * (cellHeightPx + gapPx)
                            ),
                            widthDp = cellWidthDp,
                            heightDp = cellHeightDp,
                            widthPx = cellWidthPx,
                            heightPx = cellHeightPx,
                            showLabel = true,
                            circular = false
                        )
                    }
                }

                SidebarLayoutStyle.SLIM_DOCK -> {
                    val dockPadH = 10.dp
                    val dockPadV = 12.dp
                    val tileWDp = 68.dp
                    val tileHDp = 64.dp
                    val tileWPx = with(density) { tileWDp.toPx() }
                    val tileHPx = with(density) { tileHDp.toPx() }
                    val padHPx = with(density) { dockPadH.toPx() }
                    val padVPx = with(density) { dockPadV.toPx() }
                    val count = localItems.size.coerceAtLeast(1)
                    dockBgWidthDp = tileWDp + dockPadH * 2
                    dockBgHeightDp = dockPadV * 2 + tileHDp * count + gapDp * (count - 1)
                    val dockBgWPx = with(density) { dockBgWidthDp.toPx() }
                    dockBgLeftPx = if (side == EdgeSide.RIGHT) (widthPx - dockBgWPx).coerceAtLeast(0f) else 0f
                    containerHeightDp = dockBgHeightDp
                    slots = List(localItems.size) { idx ->
                        ShortcutSlotSpec(
                            topLeft = Offset(
                                x = dockBgLeftPx + padHPx,
                                y = padVPx + idx * (tileHPx + gapPx)
                            ),
                            widthDp = tileWDp,
                            heightDp = tileHDp,
                            widthPx = tileWPx,
                            heightPx = tileHPx,
                            showLabel = false,
                            circular = false
                        )
                    }
                }

                SidebarLayoutStyle.RADIAL_PIE -> {
                    val arcHeightDp = 290.dp
                    val arcHeightPx = with(density) { arcHeightDp.toPx() }
                    val nodeSizeDp = 68.dp
                    val nodeSizePx = with(density) { nodeSizeDp.toPx() }
                    val overflowNodeDp = 64.dp
                    val overflowNodePx = with(density) { overflowNodeDp.toPx() }
                    val innerCount = minOf(localItems.size, 7)
                    val anchorX = if (side == EdgeSide.RIGHT) widthPx else 0f
                    val anchorY = arcHeightPx / 2f
                    val radiusPx = (minOf(widthPx * 0.62f, arcHeightPx * 0.43f)).coerceAtLeast(nodeSizePx * 1.35f)
                    val startDeg = if (side == EdgeSide.RIGHT) 252.0 else -72.0
                    val endDeg = if (side == EdgeSide.RIGHT) 108.0 else 72.0

                    val overflowCount = (localItems.size - 7).coerceAtLeast(0)
                    val overflowCols = ((widthPx + gapPx) / (overflowNodePx + gapPx)).toInt().coerceAtLeast(1)
                    val overflowTopDp = arcHeightDp + 38.dp
                    val overflowTopPx = with(density) { overflowTopDp.toPx() }
                    if (overflowCount > 0) {
                        pieOverflowHeaderTopDp = arcHeightDp + 8.dp
                        val overflowRows = (overflowCount + overflowCols - 1) / overflowCols
                        containerHeightDp = overflowTopDp + overflowNodeDp * overflowRows + gapDp * (overflowRows - 1)
                    } else {
                        containerHeightDp = arcHeightDp
                    }

                    slots = List(localItems.size) { idx ->
                        if (idx < 7) {
                            val frac = if (innerCount == 1) 0.5 else idx.toDouble() / (innerCount - 1).toDouble()
                            val rad = Math.toRadians(startDeg + (endDeg - startDeg) * frac)
                            val cx = anchorX + (radiusPx * cos(rad)).toFloat()
                            val cy = anchorY + (radiusPx * sin(rad)).toFloat()
                            val leftPx = (cx - nodeSizePx / 2f).coerceIn(0f, (widthPx - nodeSizePx).coerceAtLeast(0f))
                            val topPx = (cy - nodeSizePx / 2f).coerceIn(0f, (arcHeightPx - nodeSizePx).coerceAtLeast(0f))
                            ShortcutSlotSpec(
                                topLeft = Offset(leftPx, topPx),
                                widthDp = nodeSizeDp,
                                heightDp = nodeSizeDp,
                                widthPx = nodeSizePx,
                                heightPx = nodeSizePx,
                                showLabel = false,
                                circular = true
                            )
                        } else {
                            val oIdx = idx - 7
                            val oRow = oIdx / overflowCols
                            val oCol = oIdx % overflowCols
                            ShortcutSlotSpec(
                                topLeft = Offset(
                                    x = oCol * (overflowNodePx + gapPx),
                                    y = overflowTopPx + oRow * (overflowNodePx + gapPx)
                                ),
                                widthDp = overflowNodeDp,
                                heightDp = overflowNodeDp,
                                widthPx = overflowNodePx,
                                heightPx = overflowNodePx,
                                showLabel = false,
                                circular = true
                            )
                        }
                    }
                }
            }

            val latestSlots by rememberUpdatedState(slots)
            val latestLocalItems by rememberUpdatedState(localItems)
            var dragGrabOffset by remember { mutableStateOf(Offset.Zero) }

            fun finishDrag() {
                val before = dragStartSnapshot
                val after = latestLocalItems.toList()
                draggingId = null
                dragStartSnapshot = null
                if (before != null && before != after) {
                    onCommitOrder(before, after)
                }
            }

            fun handleDragAt(pointerPos: Offset) {
                val activeId = draggingId ?: return
                dragPosition = pointerPos - dragGrabOffset
                lastReleasePosition = dragPosition
                val curItems = latestLocalItems
                val fromIdx = curItems.indexOfFirst { it.id == activeId }
                val fromSlot = latestSlots.getOrNull(fromIdx) ?: return
                if (fromIdx < 0) return

                val draggedCenter = dragPosition + Offset(fromSlot.widthPx / 2f, fromSlot.heightPx / 2f)
                var bestIdx = -1
                var bestDistSq = Float.MAX_VALUE
                latestSlots.forEachIndexed { idx, slot ->
                    if (idx == fromIdx) return@forEachIndexed
                    // Use inner 68% core hit zone so grazing the edge between two slots never oscillates
                    val insetX = slot.widthPx * 0.16f
                    val insetY = slot.heightPx * 0.16f
                    val left = slot.topLeft.x + insetX
                    val top = slot.topLeft.y + insetY
                    val right = slot.topLeft.x + slot.widthPx - insetX
                    val bottom = slot.topLeft.y + slot.heightPx - insetY
                    if (draggedCenter.x in left..right && draggedCenter.y in top..bottom) {
                        val cx = slot.topLeft.x + slot.widthPx / 2f
                        val cy = slot.topLeft.y + slot.heightPx / 2f
                        val dx = draggedCenter.x - cx
                        val dy = draggedCenter.y - cy
                        val dSq = dx * dx + dy * dy
                        if (dSq < bestDistSq) {
                            bestDistSq = dSq
                            bestIdx = idx
                        }
                    }
                }
                if (bestIdx >= 0 && bestIdx != fromIdx) {
                    val mutable = curItems.toMutableList()
                    val moved = mutable.removeAt(fromIdx)
                    mutable.add(bestIdx, moved)
                    localItems = mutable
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeightDp)
                    .pointerInput(layoutStyle, side, gridColumns) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startPos ->
                                val hitIdx = latestSlots.indexOfFirst { slot ->
                                    startPos.x in slot.topLeft.x..(slot.topLeft.x + slot.widthPx) &&
                                        startPos.y in slot.topLeft.y..(slot.topLeft.y + slot.heightPx)
                                }
                                if (hitIdx >= 0) {
                                    val curItems = latestLocalItems
                                    val item = curItems.getOrNull(hitIdx) ?: return@detectDragGesturesAfterLongPress
                                    val slot = latestSlots[hitIdx]
                                    dragStartSnapshot = curItems.toList()
                                    draggingId = item.id
                                    dragGrabOffset = startPos - slot.topLeft
                                    dragPosition = slot.topLeft
                                    lastReleasePosition = slot.topLeft
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onDragEnd = { finishDrag() },
                            onDragCancel = { finishDrag() },
                            onDrag = { change, _ ->
                                if (draggingId != null) {
                                    change.consume()
                                    handleDragAt(change.position)
                                }
                            }
                        )
                    }
            ) {
                // Mode-specific static backdrops
                if (layoutStyle == SidebarLayoutStyle.SLIM_DOCK) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dockBgLeftPx.roundToInt(), 0) }
                            .size(width = dockBgWidthDp, height = dockBgHeightDp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                    )
                }

                pieOverflowHeaderTopDp?.let { headerTop ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = headerTop),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HorizontalDivider()
                        Text(
                            "Outer Ring (${localItems.size - 7})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Render every shortcut tile with stable key(item.id) so displaced items visibly glide to their new slot
                localItems.forEachIndexed { idx, item ->
                    val slot = slots.getOrNull(idx) ?: return@forEachIndexed
                    key(item.id) {
                        val isDragging = draggingId == item.id
                        val animPos = remember(layoutStyle) { Animatable(slot.topLeft, Offset.VectorConverter) }
                        var wasDragging by remember { mutableStateOf(false) }

                        LaunchedEffect(slot.topLeft, isDragging) {
                            if (isDragging) {
                                wasDragging = true
                            } else {
                                if (wasDragging) {
                                    wasDragging = false
                                    animPos.snapTo(lastReleasePosition)
                                }
                                animPos.animateTo(
                                    targetValue = slot.topLeft,
                                    animationSpec = spring(
                                        dampingRatio = 0.85f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }

                        val renderPos = if (isDragging) dragPosition else animPos.value
                        ShortcutDraggableTile(
                            item = item,
                            isDragging = isDragging,
                            showLabel = slot.showLabel,
                            circular = slot.circular,
                            modifier = Modifier
                                .offset { IntOffset(renderPos.x.roundToInt(), renderPos.y.roundToInt()) }
                                .size(width = slot.widthDp, height = slot.heightDp),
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

@Composable
private fun ShortcutDraggableTile(
    item: ShortcutItem,
    isDragging: Boolean,
    showLabel: Boolean,
    circular: Boolean,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(14.dp)

    // Outer unclipped Box holds the tile surface (inset) + solid delete badge on the outer top-right rim
    Box(
        modifier = modifier
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer {
                scaleX = if (isDragging) 1.08f else 1f
                scaleY = if (isDragging) 1.08f else 1f
            }
    ) {
        // Inner clipped tile surface (inset by 4dp so the outer delete badge is never clipped or crowded on the icon)
        Box(
            modifier = Modifier
                .fillMaxSize()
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
                .clickable(enabled = item is ShortcutItem.FolderShortcut) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = if (showLabel) 6.dp else 4.dp),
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

