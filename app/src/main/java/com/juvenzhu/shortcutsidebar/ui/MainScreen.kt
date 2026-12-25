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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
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
                    onUpdateEdge = { updated -> onUpdateSettings { it.withEdge(updated) } },
                    onUpdateSettings = onUpdateSettings
                )
                2 -> ShortcutsTab(
                    settings = settings,
                    permissions = permissions,
                    onUpdateSettings = onUpdateSettings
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

        // Collapsible Permissions Hub (folded by default to keep Home clean)
        var permissionsExpanded by remember { mutableStateOf(false) }
        val activePermsCount = listOf(
            permissions.overlayGranted,
            permissions.notificationsGranted,
            permissions.batteryUnrestricted,
            permissions.usageStatsGranted,
            permissions.accessibilityEnabled
        ).count { it }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { permissionsExpanded = !permissionsExpanded },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (permissions.overlayGranted) {
                                "Ready · $activePermsCount of 5 enabled (tap to configure)"
                            } else {
                                "Tap to grant Display over other apps"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (permissionsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (permissionsExpanded) "Collapse" else "Expand"
                    )
                }

                if (permissionsExpanded) {
                    HorizontalDivider()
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
                        title = "Unrestricted Battery (Optional)",
                        subtitle = "Prevents Pixel battery optimization from pausing the sidebar",
                        granted = permissions.batteryUnrestricted,
                        actionLabel = "Settings",
                        onAction = { context.startActivity(PermissionHelper.batteryOptimizationSettingsIntent(context)) }
                    )
                    HorizontalDivider()
                    PermissionRow(
                        title = "Usage Access (Optional)",
                        subtitle = "For Recent Apps and per-app Shortcut Set auto-switching",
                        granted = permissions.usageStatsGranted,
                        actionLabel = "Configure",
                        onAction = { context.startActivity(PermissionHelper.usageAccessSettingsIntent()) }
                    )
                    HorizontalDivider()
                    PermissionRow(
                        title = "Accessibility Actions (Optional)",
                        subtitle = "For Back / Home / Lock / Screenshot (screen reading disabled)",
                        granted = permissions.accessibilityEnabled,
                        actionLabel = "Configure",
                        onAction = { context.startActivity(PermissionHelper.accessibilitySettingsIntent()) }
                    )
                }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                scope.launch {
                                    updateState = UpdateState.Checking
                                    updateState = AppUpdater.checkForUpdate(settings.githubToken)
                                }
                            }
                        ) {
                            Text("Retry Check")
                        }
                        TextButton(onClick = { showTokenConfig = !showTokenConfig }) {
                            Text("Private Repo Token")
                        }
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
    onUpdateEdge: (EdgeConfig) -> Unit,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val edge = settings.edge(selectedSide)
    val sets = settings.normalized().shortcutSets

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

        // Mirror Left & Right Edge Settings
        Card(
            colors = CardDefaults.cardColors(
                containerColor = if (settings.mirrorEdges) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SwitchRow(
                    title = "Sync Left & Right Edge Settings",
                    subtitle = "Both edges share identical layout, handle geometry, trigger, and Shortcut Set so you only set it up once",
                    checked = settings.mirrorEdges,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { current ->
                            if (enabled) current.enableMirrorFrom(selectedSide)
                            else current.copy(mirrorEdges = false)
                        }
                    }
                )
            }
        }

        // Assigned Shortcut Set & Scenario Auto-Switch
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (settings.mirrorEdges) "Shortcut Set (Both Edges)" else "Shortcut Set (${edge.side.displayName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sets.forEach { set ->
                        FilterChip(
                            selected = edge.assignedSetId == set.id,
                            onClick = { onUpdateEdge(edge.copy(assignedSetId = set.id)) },
                            label = { Text("${set.name} (${set.items.size})") },
                            trailingIcon = if (set.triggerAppPackages.isNotEmpty()) {
                                {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = "Has scenario",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
                HorizontalDivider()
                SwitchRow(
                    title = "Auto-Switch by App Scenario",
                    subtitle = "Automatically switch to a matching Shortcut Set when using specific apps",
                    checked = edge.enableScenarioAutoSwitch,
                    onCheckedChange = { onUpdateEdge(edge.copy(enableScenarioAutoSwitch = it)) }
                )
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

                HorizontalDivider()

                SwitchRow(
                    title = "Keep Open After Lifting Finger",
                    subtitle = "ON: stays on screen until you tap. OFF: releases to select or auto-folds back up immediately.",
                    checked = edge.stayOpenOnRelease,
                    onCheckedChange = { onUpdateEdge(edge.copy(stayOpenOnRelease = it)) }
                )

                HorizontalDivider()

                SwitchRow(
                    title = "Pop Out at Touch Point",
                    subtitle = "ON: opens where your finger touched the edge. OFF: centered vertically on screen.",
                    checked = edge.anchorToTouchPoint,
                    onCheckedChange = { onUpdateEdge(edge.copy(anchorToTouchPoint = it)) }
                )
            }
        }

        // Radial / Pie Menu Hover-Hold Shortcut Set Switching
        if (edge.layoutStyle == SidebarLayoutStyle.RADIAL_PIE) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pie Hover-Hold Set Switch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Hold your finger over an icon in the Pie Menu for the set delay to switch to another Shortcut Set. Move your finger away to return to your default set.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = edge.radialHoverSwitchSetId == null,
                            onClick = { onUpdateEdge(edge.copy(radialHoverSwitchSetId = null)) },
                            label = { Text("Off") }
                        )
                        sets.filter { it.id != edge.assignedSetId }.forEach { set ->
                            FilterChip(
                                selected = edge.radialHoverSwitchSetId == set.id,
                                onClick = { onUpdateEdge(edge.copy(radialHoverSwitchSetId = set.id)) },
                                label = { Text(set.name) }
                            )
                        }
                    }
                    if (sets.size <= 1) {
                        Text(
                            "Create a 2nd Shortcut Set in the Shortcuts tab to use hover-hold switching.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (edge.radialHoverSwitchSetId != null) {
                        LabeledSlider(
                            label = "Hover Hold Delay (${edge.radialHoverSwitchDelayMs} ms)",
                            value = edge.radialHoverSwitchDelayMs.toFloat(),
                            range = 200f..1200f,
                            onChange = { ms ->
                                val rounded = ((ms / 50f).roundToInt() * 50).coerceIn(200, 1200)
                                onUpdateEdge(edge.copy(radialHoverSwitchDelayMs = rounded))
                            }
                        )
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val topPct = (edge.handleTopFraction.coerceIn(0f, 0.99f) * 100f).roundToInt()
                val bottomPct = (edge.handleBottomFraction.coerceIn(edge.handleTopFraction + 0.01f, 1f) * 100f).roundToInt()

                Text("Edge Handle Trigger Zones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Set the exact top & bottom bounds (0% = very top, 100% = very bottom). Optionally add a 2nd zone so there can be a gap in between.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Zone 1 · Top: $topPct%  ·  Bottom: $bottomPct%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                RangeSlider(
                    value = edge.handleTopFraction.coerceIn(0f, 0.98f)..edge.handleBottomFraction.coerceIn(0.02f, 1f),
                    onValueChange = { range ->
                        val t = range.start.coerceIn(0f, 0.98f)
                        val b = range.endInclusive.coerceIn((t + 0.02f).coerceAtMost(1f), 1f)
                        onUpdateEdge(edge.copy(handleTopFraction = t, handleBottomFraction = b))
                    },
                    valueRange = 0f..1f
                )

                if (edge.secondaryZoneEnabled) {
                    val top2Pct = (edge.secondaryTopFraction.coerceIn(0f, 0.99f) * 100f).roundToInt()
                    val bottom2Pct = (edge.secondaryBottomFraction.coerceIn(edge.secondaryTopFraction + 0.01f, 1f) * 100f).roundToInt()
                    HorizontalDivider()
                    Text(
                        text = "Zone 2 · Top: $top2Pct%  ·  Bottom: $bottom2Pct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    RangeSlider(
                        value = edge.secondaryTopFraction.coerceIn(0f, 0.98f)..edge.secondaryBottomFraction.coerceIn(0.02f, 1f),
                        onValueChange = { range ->
                            val t = range.start.coerceIn(0f, 0.98f)
                            val b = range.endInclusive.coerceIn((t + 0.02f).coerceAtMost(1f), 1f)
                            onUpdateEdge(edge.copy(secondaryTopFraction = t, secondaryBottomFraction = b))
                        },
                        valueRange = 0f..1f
                    )
                }

                // + / - toggle button for 2nd trigger zone
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onUpdateEdge(edge.copy(secondaryZoneEnabled = !edge.secondaryZoneEnabled)) }
                ) {
                    Icon(
                        imageVector = if (edge.secondaryZoneEnabled) Icons.Default.Remove else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (edge.secondaryZoneEnabled) "Remove 2nd Trigger Zone" else "Add 2nd Trigger Zone")
                }

                HorizontalDivider()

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
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurfaceVariant,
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
