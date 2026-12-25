package com.juvenzhu.shortcutsidebar.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.ShortcutSet
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import com.juvenzhu.shortcutsidebar.overlay.ShortcutIconFactory
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppInfo
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShortcutsTab(
    settings: SidebarSettings,
    permissions: PermissionSnapshot,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val sets = settings.normalized().shortcutSets

    var selectedSetId by remember(sets) {
        mutableStateOf(
            if (sets.any { it.id == settings.rightEdge.assignedSetId }) settings.rightEdge.assignedSetId
            else sets.first().id
        )
    }
    val activeSet = sets.firstOrNull { it.id == selectedSetId } ?: sets.first()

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
                                "Save multiple sets, assign to Left/Right edges, or auto-switch per app",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Set selector chips + New Set
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sets.forEach { set ->
                            FilterChip(
                                selected = set.id == activeSet.id,
                                onClick = { selectedSetId = set.id },
                                label = { Text("${set.name} (${set.items.size})") },
                                leadingIcon = if (set.id == activeSet.id) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                        AssistChip(
                            onClick = { showNewSetDialog = true },
                            label = { Text("New Set") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    // Set management actions (Rename / Duplicate / Delete)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = { showRenameSetDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rename")
                        }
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
                        if (sets.size > 1) {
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
                            "Optional: Pick apps (e.g. YouTube, Games, Work apps) so the sidebar automatically switches to \"${activeSet.name}\" whenever you use them.",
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

        // 2. ADD ITEMS TO ACTIVE SET
        item(key = "add_items_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Items in \"${activeSet.name}\"",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { showAppPicker = true },
                        label = { Text("Add App") },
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
                        label = { Text("Sub-Folder") },
                        leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }
            }
        }

        // 3. ITEMS LIST WITH REAL ICONS & OFFICIAL NAMES ONLY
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(activeSet.items, key = { it.id }) { item ->
                val index = activeSet.items.indexOf(item)
                Card(shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = item is ShortcutItem.FolderShortcut) {
                                if (item is ShortcutItem.FolderShortcut) {
                                    editingFolder = item
                                    showFolderDialog = true
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShortcutItemIcon(item = item, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.label,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when (item) {
                                is ShortcutItem.AppShortcut -> "App"
                                is ShortcutItem.FolderShortcut -> "Sub-Folder · ${item.items.size} items (tap to edit)"
                                is ShortcutItem.QuickToggleShortcut -> "Quick Toggle"
                                is ShortcutItem.SystemActionShortcut -> "System Action · Accessibility"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                updateActiveSet { s ->
                                    val mutable = s.items.toMutableList()
                                    val removed = mutable.removeAt(index)
                                    mutable.add(index - 1, removed)
                                    s.copy(items = mutable)
                                }
                            }
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                        }
                        IconButton(
                            enabled = index < activeSet.items.lastIndex,
                            onClick = {
                                updateActiveSet { s ->
                                    val mutable = s.items.toMutableList()
                                    val removed = mutable.removeAt(index)
                                    mutable.add(index + 1, removed)
                                    s.copy(items = mutable)
                                }
                            }
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                        }
                        IconButton(
                            onClick = {
                                updateActiveSet { s -> s.copy(items = s.items.filterNot { it.id == item.id }) }
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove")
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
                val newSet = ShortcutSet(
                    id = UUID.randomUUID().toString(),
                    name = name
                )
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

    // Dialog: Scenario Auto-Switch Apps Picker (real icons, official names only)
    if (showScenarioAppsDialog) {
        MultiAppPickerDialog(
            title = "Auto-Switch Apps for \"${activeSet.name}\"",
            subtitle = "When you open the sidebar while using any checked app, it will automatically switch to this Shortcut Set.",
            apps = allApps,
            initialSelectedPackages = activeSet.triggerAppPackages,
            onDismiss = { showScenarioAppsDialog = false },
            onSave = { selectedPkgs ->
                updateActiveSet { it.copy(triggerAppPackages = selectedPkgs) }
                showScenarioAppsDialog = false
            }
        )
    }

    // Dialog: Add Single App (real icons, official names only)
    if (showAppPicker) {
        AppPickerDialog(
            apps = allApps,
            onDismiss = { showAppPicker = false },
            onSelect = { app ->
                val newItem = ShortcutItem.AppShortcut(
                    id = UUID.randomUUID().toString(),
                    packageName = app.packageName,
                    label = app.label
                )
                updateActiveSet { it.copy(items = it.items + newItem) }
                showAppPicker = false
            }
        )
    }

    // Dialog: Sub-Folder Editor (real icons, official names only)
    if (showFolderDialog) {
        FolderEditorDialog(
            existing = editingFolder,
            apps = allApps,
            onDismiss = {
                showFolderDialog = false
                editingFolder = null
            },
            onSave = { folder ->
                updateActiveSet { s ->
                    val updatedItems = if (editingFolder != null) {
                        s.items.map { if (it.id == folder.id) folder else it }
                    } else {
                        s.items + folder
                    }
                    s.copy(items = updatedItems)
                }
                showFolderDialog = false
                editingFolder = null
            }
        )
    }

    // Dialog: Add Quick Toggle (with colored icons!)
    if (showToggleDialog) {
        AlertDialog(
            onDismissRequest = { showToggleDialog = false },
            title = { Text("Add Quick Toggle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    QuickToggleType.entries.forEach { toggle ->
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
                                    updateActiveSet { it.copy(items = it.items + item) }
                                    showToggleDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShortcutItemIcon(item = previewItem, size = 34.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(toggle.displayName, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showToggleDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: Add System Action (with colored icons!)
    if (showSystemDialog) {
        AlertDialog(
            onDismissRequest = { showSystemDialog = false },
            title = { Text("Add System Action") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Uses optional Accessibility Actions (screen reading is disabled).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    SystemActionType.entries.forEach { action ->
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
                                    updateActiveSet { it.copy(items = it.items + item) }
                                    showSystemDialog = false
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ShortcutItemIcon(item = previewItem, size = 34.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(action.displayName, fontWeight = FontWeight.Medium)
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose an App") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val checked = selected.contains(app.packageName)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selected.remove(app.packageName)
                                    else selected.add(app.packageName)
                                }
                                .padding(vertical = 6.dp),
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
                            AppIconImage(packageName = app.packageName, label = app.label, size = 32.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(onClick = { onSave(selected.toList()) }) {
                Text("Save (${selected.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FolderEditorDialog(
    existing: ShortcutItem.FolderShortcut?,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (ShortcutItem.FolderShortcut) -> Unit
) {
    var name by remember { mutableStateOf(existing?.label ?: "My Folder") }
    var query by remember { mutableStateOf("") }
    val selectedPackages = remember {
        mutableStateListOf<String>().apply {
            existing?.items?.filterIsInstance<ShortcutItem.AppShortcut>()?.forEach { add(it.packageName) }
        }
    }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps
        else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Sub-Folder" else "Edit Sub-Folder") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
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
                            AppIconImage(packageName = app.packageName, label = app.label, size = 30.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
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
                }
            ) {
                Text("Save (${selectedPackages.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
