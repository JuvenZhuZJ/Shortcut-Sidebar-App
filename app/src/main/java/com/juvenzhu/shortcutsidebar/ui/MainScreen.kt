package com.juvenzhu.shortcutsidebar.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewSidebar
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.juvenzhu.shortcutsidebar.BuildConfig
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import com.juvenzhu.shortcutsidebar.data.TriggerMode
import com.juvenzhu.shortcutsidebar.data.VisualThemeMode
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppInfo
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import com.juvenzhu.shortcutsidebar.update.AppUpdater
import com.juvenzhu.shortcutsidebar.update.UpdateState
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

data class PermissionSnapshot(
    val overlayGranted: Boolean,
    val notificationsGranted: Boolean,
    val usageStatsGranted: Boolean,
    val accessibilityEnabled: Boolean,
    val batteryUnrestricted: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    settings: SidebarSettings,
    permissions: PermissionSnapshot,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit,
    onToggleService: (Boolean) -> Unit,
    onRefreshPermissions: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedEdgeSide by remember { mutableStateOf(EdgeSide.RIGHT) }

    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Shortcut Sidebar", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · Privacy-First Local Sidebar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.ViewSidebar, contentDescription = null) },
                    label = { Text("Edges") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Apps, contentDescription = null) },
                    label = { Text("Shortcuts") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Palette, contentDescription = null) },
                    label = { Text("Style") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> HomeTab(
                    settings = settings,
                    permissions = permissions,
                    onToggleService = { enabled ->
                        if (enabled && !permissions.overlayGranted) {
                            context.startActivity(PermissionHelper.overlaySettingsIntent(context))
                        } else {
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.notificationsGranted) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleService(enabled)
                        }
                    },
                    onUpdateSettings = onUpdateSettings,
                    onRequestNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                1 -> EdgesTab(
                    settings = settings,
                    permissions = permissions,
                    selectedSide = selectedEdgeSide,
                    onSelectSide = { selectedEdgeSide = it },
                    onUpdateEdge = { updated -> onUpdateSettings { it.withEdge(updated) } }
                )
                2 -> ShortcutsTab(
                    settings = settings,
                    selectedSide = selectedEdgeSide,
                    onSelectSide = { selectedEdgeSide = it },
                    onUpdateEdge = { updated -> onUpdateSettings { it.withEdge(updated) } }
                )
                3 -> StyleAndPrivacyTab(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }
}

@Composable
private fun HomeTab(
    settings: SidebarSettings,
    permissions: PermissionSnapshot,
    onToggleService: (Boolean) -> Unit,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit,
    onRequestNotification: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master toggle card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (settings.serviceEnabled && permissions.overlayGranted) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(22.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (settings.serviceEnabled && permissions.overlayGranted) {
                            "Sidebar Active"
                        } else {
                            "Sidebar Paused"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (!permissions.overlayGranted) {
                            "Grant \"Display over other apps\" to activate"
                        } else {
                            val activeEdges = buildList {
                                if (settings.rightEdge.enabled) add("Right")
                                if (settings.leftEdge.enabled) add("Left")
                            }.joinToString(" & ").ifEmpty { "No edges enabled" }
                            "Active edges: $activeEdges"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = settings.serviceEnabled && permissions.overlayGranted,
                    onCheckedChange = onToggleService
                )
            }
        }

        // Core behavior card
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stability & Behavior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                SwitchRow(
                    title = "Start automatically on reboot",
                    subtitle = "Restores edge handles after restarting your phone",
                    checked = settings.startOnBoot,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(startOnBoot = v) } }
                )
                HorizontalDivider()
                SwitchRow(
                    title = "Auto-hide in landscape",
                    subtitle = "Hides edge handles during landscape games & videos",
                    checked = settings.autoHideLandscape,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideLandscape = v) } }
                )
                HorizontalDivider()
                SwitchRow(
                    title = "Haptic feedback",
                    subtitle = "Subtle vibration on edge swipe and shortcut tap",
                    checked = settings.hapticFeedback,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } }
                )
            }
        }

        // Permissions Hub
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                PermissionRow(
                    title = "Display over other apps (Required)",
                    subtitle = "Draws the edge handle & sidebar panel on top of other apps",
                    granted = permissions.overlayGranted,
                    actionLabel = "Grant",
                    onAction = { context.startActivity(PermissionHelper.overlaySettingsIntent(context)) }
                )
                if (!permissions.overlayGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Blocked by Restricted Settings? Tap App Info → ⋮ → Allow restricted settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        TextButton(
                            onClick = { context.startActivity(PermissionHelper.appDetailsSettingsIntent(context)) }
                        ) {
                            Text("App Info")
                        }
                    }
                }
                HorizontalDivider()
                PermissionRow(
                    title = "Notification (Recommended)",
                    subtitle = "Silent low-priority status notification keeps the service alive",
                    granted = permissions.notificationsGranted,
                    actionLabel = "Allow",
                    onAction = onRequestNotification
                )
                HorizontalDivider()
                PermissionRow(
                    title = "Unrestricted Battery (Recommended)",
                    subtitle = "Prevents Pixel battery optimization from killing the sidebar",
                    granted = permissions.batteryUnrestricted,
                    actionLabel = "Settings",
                    onAction = { context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context)) }
                )
                HorizontalDivider()
                PermissionRow(
                    title = "Usage Access (Optional)",
                    subtitle = "Only needed if you turn on Recent Apps inside an edge",
                    granted = permissions.usageStatsGranted,
                    actionLabel = "Configure",
                    onAction = { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                )
                HorizontalDivider()
                PermissionRow(
                    title = "Accessibility Actions (Optional)",
                    subtitle = "Only for Back / Home / Lock / Screenshot. Screen reading is disabled.",
                    granted = permissions.accessibilityEnabled,
                    actionLabel = "Configure",
                    onAction = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                )
            }
        }

        // In-App Updater Card
        AppUpdateCard(
            settings = settings,
            onUpdateSettings = onUpdateSettings
        )
    }
}

@Composable
private fun AppUpdateCard(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    var showTokenConfig by remember { mutableStateOf(false) }
    var tokenDraft by remember(settings.githubToken) { mutableStateOf(settings.githubToken) }

    Card(shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Updates", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Installed: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { showTokenConfig = !showTokenConfig }) {
                    Text(if (settings.githubToken.isNotBlank()) "Token ✓" else "Token")
                }
            }

            if (showTokenConfig) {
                Text(
                    "Only needed while JuvenZhuZJ/Shortcut-Sidebar-App is private. Paste a fine-grained GitHub token with Contents: Read access (stored locally).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = { tokenDraft = it },
                    label = { Text("GitHub Read-Only Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            onUpdateSettings { it.copy(githubToken = tokenDraft.trim()) }
                            showTokenConfig = false
                        }
                    ) {
                        Text("Save Token")
                    }
                    if (settings.githubToken.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                tokenDraft = ""
                                onUpdateSettings { it.copy(githubToken = "") }
                                showTokenConfig = false
                            }
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }

            when (val state = updateState) {
                is UpdateState.Idle -> {
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                updateState = UpdateState.Checking
                                updateState = AppUpdater.checkForUpdate(settings.githubToken)
                            }
                        }
                    ) {
                        Text("Check for Updates")
                    }
                }

                is UpdateState.Checking -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Checking GitHub for new version...", style = MaterialTheme.typography.bodyMedium)
                    }
                }

                is UpdateState.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                        Text("You're up to date (v${state.currentVersion})", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                updateState = UpdateState.Checking
                                updateState = AppUpdater.checkForUpdate(settings.githubToken)
                            }
                        }
                    ) {
                        Text("Check Again")
                    }
                }

                is UpdateState.Available -> {
                    Text(
                        "Update available: v${state.manifest.versionName} (build ${state.manifest.versionCode})",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (state.manifest.releaseNotes.isNotBlank()) {
                        Text(state.manifest.releaseNotes, style = MaterialTheme.typography.bodySmall)
                    }
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                updateState = UpdateState.Downloading(state.manifest, 0f)
                                val result = AppUpdater.downloadUpdate(
                                    context = context,
                                    manifest = state.manifest,
                                    githubToken = settings.githubToken,
                                    onProgress = { pct ->
                                        updateState = UpdateState.Downloading(state.manifest, pct)
                                    }
                                )
                                updateState = result
                                if (result is UpdateState.ReadyToInstall) {
                                    AppUpdater.launchInstall(context, result.apkFile)
                                }
                            }
                        }
                    ) {
                        Text("Download & Install v${state.manifest.versionName}")
                    }
                }

                is UpdateState.Downloading -> {
                    Text(
                        "Downloading v${state.manifest.versionName}... ${(state.progress * 100).roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                is UpdateState.ReadyToInstall -> {
                    Text(
                        "v${state.manifest.versionName} downloaded & verified!",
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E7D32)
                    )
                    FilledTonalButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { AppUpdater.launchInstall(context, state.apkFile) }
                    ) {
                        Text("Install Update Now")
                    }
                }

                is UpdateState.Error -> {
                    Text(
                        state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                updateState = UpdateState.Checking
                                updateState = AppUpdater.checkForUpdate(settings.githubToken)
                            }
                        }
                    ) {
                        Text("Retry Check")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EdgesTab(
    settings: SidebarSettings,
    permissions: PermissionSnapshot,
    selectedSide: EdgeSide,
    onSelectSide: (EdgeSide) -> Unit,
    onUpdateEdge: (EdgeConfig) -> Unit
) {
    val context = LocalContext.current
    val edge = settings.edge(selectedSide)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            EdgeSide.entries.forEachIndexed { idx, side ->
                SegmentedButton(
                    selected = selectedSide == side,
                    onClick = { onSelectSide(side) },
                    shape = SegmentedButtonDefaults.itemShape(idx, EdgeSide.entries.size)
                ) {
                    val activeTag = if (settings.edge(side).enabled) " ●" else ""
                    Text("${side.displayName}$activeTag")
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SwitchRow(
                    title = "Enable ${edge.side.displayName}",
                    subtitle = "You can enable one edge or both edges independently",
                    checked = edge.enabled,
                    onCheckedChange = { onUpdateEdge(edge.copy(enabled = it)) }
                )

                HorizontalDivider()

                Text("Sidebar Layout", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                SidebarLayoutStyle.entries.forEach { style ->
                    val selected = edge.layoutStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                            .clickable { onUpdateEdge(edge.copy(layoutStyle = style)) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.displayName, fontWeight = FontWeight.Medium)
                            Text(
                                style.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (edge.layoutStyle == SidebarLayoutStyle.GRID_PANEL) {
                    Spacer(Modifier.height(4.dp))
                    Text("Grid Columns: ${edge.gridColumns}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = edge.gridColumns.toFloat(),
                        onValueChange = { onUpdateEdge(edge.copy(gridColumns = it.roundToInt().coerceIn(2, 4))) },
                        valueRange = 2f..4f,
                        steps = 1
                    )
                }

                HorizontalDivider()

                Text("Open Trigger", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TriggerMode.entries.forEach { mode ->
                        FilterChip(
                            selected = edge.triggerMode == mode,
                            onClick = { onUpdateEdge(edge.copy(triggerMode = mode)) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val maxHandleHeightDp = remember(context) {
                    val dm = context.resources.displayMetrics
                    val wm = context.getSystemService(android.content.Context.WINDOW_SERVICE) as? android.view.WindowManager
                    val screenPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
                        wm.currentWindowMetrics.bounds.height()
                    } else {
                        dm.heightPixels
                    }
                    (screenPx / dm.density).roundToInt().coerceAtLeast(600)
                }

                Text("Edge Handle Geometry", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Position goes from very top (0%) to very bottom (100%), height from 6dp to full edge ($maxHandleHeightDp dp), and visibility down to 0% (invisible).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LabeledSlider(
                    label = "Vertical Position (${(edge.verticalPositionFraction * 100).roundToInt()}%)",
                    value = edge.verticalPositionFraction,
                    range = 0f..1f,
                    onChange = { onUpdateEdge(edge.copy(verticalPositionFraction = it)) }
                )
                LabeledSlider(
                    label = if (edge.handleHeightDp >= maxHandleHeightDp) {
                        "Handle Height (Full Edge · $maxHandleHeightDp dp)"
                    } else {
                        "Handle Height (${edge.handleHeightDp} dp)"
                    },
                    value = edge.handleHeightDp.toFloat(),
                    range = 6f..maxHandleHeightDp.toFloat(),
                    onChange = { onUpdateEdge(edge.copy(handleHeightDp = it.roundToInt().coerceIn(6, maxHandleHeightDp))) }
                )
                LabeledSlider(
                    label = "Touch Width (${edge.handleWidthDp} dp)",
                    value = edge.handleWidthDp.toFloat(),
                    range = 8f..48f,
                    onChange = { onUpdateEdge(edge.copy(handleWidthDp = it.roundToInt())) }
                )
                LabeledSlider(
                    label = if (edge.handleAlpha <= 0.005f) {
                        "Handle Visibility (0% · Invisible)"
                    } else {
                        "Handle Visibility (${(edge.handleAlpha * 100).roundToInt()}%)"
                    },
                    value = edge.handleAlpha,
                    range = 0f..1f,
                    onChange = { onUpdateEdge(edge.copy(handleAlpha = if (it < 0.01f) 0f else it)) }
                )
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchRow(
                    title = "Show Recent Apps",
                    subtitle = "Displays recently used apps at the top of this sidebar",
                    checked = edge.showRecentApps,
                    onCheckedChange = { onUpdateEdge(edge.copy(showRecentApps = it)) }
                )
                if (edge.showRecentApps && !permissions.usageStatsGranted) {
                    FilledTonalButton(
                        onClick = { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                    ) {
                        Text("Grant Usage Access Permission")
                    }
                }
                if (edge.showRecentApps) {
                    LabeledSlider(
                        label = "Recent Apps Count (${edge.recentAppsCount})",
                        value = edge.recentAppsCount.toFloat(),
                        range = 2f..6f,
                        onChange = { onUpdateEdge(edge.copy(recentAppsCount = it.roundToInt())) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ShortcutsTab(
    settings: SidebarSettings,
    selectedSide: EdgeSide,
    onSelectSide: (EdgeSide) -> Unit,
    onUpdateEdge: (EdgeConfig) -> Unit
) {
    val context = LocalContext.current
    val edge = settings.edge(selectedSide)

    var allApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    LaunchedEffect(Unit) {
        allApps = withContext(Dispatchers.IO) {
            InstalledAppsProvider.loadLaunchableApps(context)
        }
    }

    var showAppPicker by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showToggleDialog by remember { mutableStateOf(false) }
    var showSystemDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<ShortcutItem.FolderShortcut?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            EdgeSide.entries.forEachIndexed { idx, side ->
                SegmentedButton(
                    selected = selectedSide == side,
                    onClick = { onSelectSide(side) },
                    shape = SegmentedButtonDefaults.itemShape(idx, EdgeSide.entries.size)
                ) {
                    Text("${side.displayName} (${settings.edge(side).items.size})")
                }
            }
        }

        // Quick Add Buttons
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
                onClick = {
                    editingFolder = null
                    showFolderDialog = true
                },
                label = { Text("New Folder") },
                leadingIcon = { Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp)) }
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
        }

        if (edge.items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No shortcuts on ${edge.side.displayName} yet.\nUse the buttons above to add apps, folders, or toggles.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(edge.items, key = { it.id }) { item ->
                    val index = edge.items.indexOf(item)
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
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (item) {
                                    is ShortcutItem.AppShortcut -> Icons.Default.Apps
                                    is ShortcutItem.FolderShortcut -> Icons.Default.Folder
                                    is ShortcutItem.QuickToggleShortcut -> Icons.Default.Tune
                                    is ShortcutItem.SystemActionShortcut -> Icons.Default.Security
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = when (item) {
                                    is ShortcutItem.AppShortcut -> "App · ${item.packageName}"
                                    is ShortcutItem.FolderShortcut -> "Folder · ${item.items.size} items (tap to edit)"
                                    is ShortcutItem.QuickToggleShortcut -> "Quick Toggle · No Accessibility needed"
                                    is ShortcutItem.SystemActionShortcut -> "System Action · Uses optional Accessibility"
                                }
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    val mutable = edge.items.toMutableList()
                                    val removed = mutable.removeAt(index)
                                    mutable.add(index - 1, removed)
                                    onUpdateEdge(edge.copy(items = mutable))
                                }
                            ) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                enabled = index < edge.items.lastIndex,
                                onClick = {
                                    val mutable = edge.items.toMutableList()
                                    val removed = mutable.removeAt(index)
                                    mutable.add(index + 1, removed)
                                    onUpdateEdge(edge.copy(items = mutable))
                                }
                            ) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(
                                onClick = {
                                    onUpdateEdge(edge.copy(items = edge.items.filterNot { it.id == item.id }))
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog: Add App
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
                onUpdateEdge(edge.copy(items = edge.items + newItem))
                showAppPicker = false
            }
        )
    }

    // Dialog: Create / Edit Folder
    if (showFolderDialog) {
        FolderEditorDialog(
            existing = editingFolder,
            apps = allApps,
            onDismiss = {
                showFolderDialog = false
                editingFolder = null
            },
            onSave = { folder ->
                val updatedItems = if (editingFolder != null) {
                    edge.items.map { if (it.id == folder.id) folder else it }
                } else {
                    edge.items + folder
                }
                onUpdateEdge(edge.copy(items = updatedItems))
                showFolderDialog = false
                editingFolder = null
            }
        )
    }

    // Dialog: Quick Toggle
    if (showToggleDialog) {
        AlertDialog(
            onDismissRequest = { showToggleDialog = false },
            title = { Text("Add Quick Toggle") },
            text = {
                Column {
                    QuickToggleType.entries.forEach { toggle ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val item = ShortcutItem.QuickToggleShortcut(
                                    id = UUID.randomUUID().toString(),
                                    toggleType = toggle
                                )
                                onUpdateEdge(edge.copy(items = edge.items + item))
                                showToggleDialog = false
                            }
                        ) {
                            Text(toggle.displayName, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showToggleDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Dialog: System Action (Opt-in Accessibility)
    if (showSystemDialog) {
        AlertDialog(
            onDismissRequest = { showSystemDialog = false },
            title = { Text("Add System Action") },
            text = {
                Column {
                    Text(
                        "Requires optional Accessibility Actions permission (screen reading is disabled).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    SystemActionType.entries.forEach { action ->
                        TextButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val item = ShortcutItem.SystemActionShortcut(
                                    id = UUID.randomUUID().toString(),
                                    actionType = action
                                )
                                onUpdateEdge(edge.copy(items = edge.items + item))
                                showSystemDialog = false
                            }
                        ) {
                            Text(action.displayName, modifier = Modifier.fillMaxWidth())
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleAndPrivacyTab(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val swatches = listOf(
        0xFF1C212E, 0xFF0F172A, 0xFF1E293B, 0xFF1A2E26,
        0xFF2D1B2E, 0xFF312219, 0xFFF3F6FB, 0xFFFFFFFF
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Sidebar Visual Style", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

                VisualThemeMode.entries.forEach { mode ->
                    val selected = settings.visualTheme == mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                            .clickable { onUpdateSettings { it.copy(visualTheme = mode) } }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(mode.displayName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        if (selected) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (settings.visualTheme == VisualThemeMode.CUSTOM) {
                    Text("Custom Background Color", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        swatches.forEach { hex ->
                            val isChosen = settings.customBgColorArgb == hex
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isChosen) 3.dp else 1.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else Color.Gray,
                                        shape = CircleShape
                                    )
                                    .clickable { onUpdateSettings { it.copy(customBgColorArgb = hex) } }
                            )
                        }
                    }
                }

                HorizontalDivider()

                LabeledSlider(
                    label = "Panel Opacity (${(settings.panelOpacity * 100).roundToInt()}%)",
                    value = settings.panelOpacity,
                    range = 0.45f..1.0f,
                    onChange = { v -> onUpdateSettings { it.copy(panelOpacity = v) } }
                )

                LabeledSlider(
                    label = "Shortcut Icon Size (${settings.iconSizeDp} dp)",
                    value = settings.iconSizeDp.toFloat(),
                    range = 36f..56f,
                    onChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.roundToInt()) } }
                )
            }
        }

        // Privacy Guarantee Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Security, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Privacy & Safety Guarantee", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Text("• On-demand network only: INTERNET is used exclusively when you tap Check/Download Update to contact api.github.com (with SHA-256 verification). Zero background requests.", style = MaterialTheme.typography.bodySmall)
                Text("• Zero analytics, ads, trackers, or third-party SDKs.", style = MaterialTheme.typography.bodySmall)
                Text("• All configuration is stored locally on-device with cloud auto-backup disabled.", style = MaterialTheme.typography.bodySmall)
                Text("• Optional Accessibility service sets canRetrieveWindowContent=\"false\" so it can never inspect screen text or passwords.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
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
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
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
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(app) }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(app.label, fontWeight = FontWeight.Medium)
                                Text(
                                    app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
        title = { Text(if (existing == null) "New Folder" else "Edit Folder") },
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

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) {
            OutlinedButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                Text(actionLabel)
            }
        } else {
            Text("On", style = MaterialTheme.typography.labelMedium, color = Color(0xFF2E7D32))
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value.coerceIn(range), onValueChange = onChange, valueRange = range)
    }
}
