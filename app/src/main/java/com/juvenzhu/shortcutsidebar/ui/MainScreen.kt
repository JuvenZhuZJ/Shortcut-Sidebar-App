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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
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
import com.juvenzhu.shortcutsidebar.data.SettingsBackupManager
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
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Use Sidebar in Settings App (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Android hides overlays in Settings by default. Turn on \"Allow screen overlays on Settings\" in Developer Options.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val opened = runCatching {
                                    context.startActivity(PermissionHelper.developerOptionsIntent())
                                }.isSuccess
                                if (!opened) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Enable Developer Options first: tap Build number 7 times in About phone.",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                    runCatching { context.startActivity(PermissionHelper.deviceInfoSettingsIntent()) }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Dev Options")
                        }
                    }
                }
            }
        }

        // Local / Cloud Drive Backup & Restore Card (uses Android Storage Access Framework)
        BackupRestoreCard(
            settings = settings,
            onUpdateSettings = onUpdateSettings
        )

        // In-App Updater Card
        AppUpdateCard(
            settings = settings,
            onUpdateSettings = onUpdateSettings
        )
    }
}

@Composable
private fun BackupRestoreCard(
    settings: SidebarSettings,
    onUpdateSettings: ((SidebarSettings) -> SidebarSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<SidebarSettings?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = SettingsBackupManager.exportToJson(settings)
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("Could not open file for writing")
                }
            }
            if (result.isSuccess) {
                isError = false
                statusMessage = "Backup saved successfully (${settings.normalized().shortcutSets.size} sets, ${settings.savedThemes.size} custom themes)."
            } else {
                isError = true
                statusMessage = "Export failed: ${result.exceptionOrNull()?.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Could not open selected file")
                    SettingsBackupManager.parseBackupJson(raw).getOrThrow()
                }
            }
            if (result.isSuccess) {
                isError = false
                pendingRestore = result.getOrThrow()
            } else {
                isError = true
                statusMessage = "Invalid backup file: ${result.exceptionOrNull()?.localizedMessage ?: "Could not parse JSON"}"
            }
        }
    }

    val normalized = settings.normalized()

    Card(shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${normalized.shortcutSets.size} shortcut sets · ${normalized.savedThemes.size} custom themes · All edge & style settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                "Save a portable JSON backup to your phone, Downloads, or Google Drive, and restore it anytime. Personal tokens are never exported.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        exportLauncher.launch(SettingsBackupManager.defaultFileName())
                    }
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export")
                }
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore")
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }

    val toRestore = pendingRestore
    if (toRestore != null) {
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore Backup?") },
            text = {
                Text(
                    "This will replace your current shortcut sets, edge settings, styles, and custom themes with the backup:\n\n" +
                        "• ${toRestore.shortcutSets.size} shortcut sets\n" +
                        "• ${toRestore.savedThemes.size} saved custom themes\n" +
                        "• Left & Right edge zones, layouts, and style preferences\n\n" +
                        "Your sidebar running status and update token will stay unchanged."
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        onUpdateSettings { current ->
                            SettingsBackupManager.mergeRestored(current, toRestore)
                        }
                        pendingRestore = null
                        isError = false
                        statusMessage = "Restored ${toRestore.shortcutSets.size} shortcut sets and ${toRestore.savedThemes.size} custom themes."
                    }
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text("Cancel")
                }
            }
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
                    text = if (settings.mirrorEdges) "Default Set (Both Edges)" else "Default Set (${edge.side.displayName})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Choose which Shortcut Set opens when you trigger this edge. Edit each set's apps and order in the Shortcuts tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                            selected = edge.assignedSetId == set.id,
                            onClick = { onUpdateEdge(edge.copy(assignedSetId = set.id)) },
                            label = { Text("${set.name} ($countLabel)") },
                            trailingIcon = if (isLeft || isRight || hasScenario) {
                                {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (isLeft) EdgeBadgePill("L")
                                        if (isRight) EdgeBadgePill("R")
                                        if (hasScenario) {
                                            Icon(
                                                Icons.Default.AutoAwesome,
                                                contentDescription = "Has scenario",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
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
                        value = edge.gridColumns.coerceIn(2, 6).toFloat(),
                        onValueChange = { onUpdateEdge(edge.copy(gridColumns = it.roundToInt().coerceIn(2, 6))) },
                        valueRange = 2f..6f,
                        steps = 3
                    )
                }

                HorizontalDivider()

                SwitchRow(
                    title = "Keep Open After Lifting Finger",
                    subtitle = "Long-hold the handle to open. ON: stays open after lifting finger. OFF: launches hovered icon or auto-folds immediately.",
                    checked = edge.stayOpenOnRelease,
                    onCheckedChange = { onUpdateEdge(edge.copy(stayOpenOnRelease = it)) }
                )
            }
        }

        // Hover-Hold Shortcut Set Switching (compact dropdown menu, available for all 3 layouts)
        Card(shape = RoundedCornerShape(18.dp)) {
            var hoverMenuExpanded by remember { mutableStateOf(false) }
            val selectedHoverSet = sets.firstOrNull { it.id == edge.radialHoverSwitchSetId }
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hover-Hold Set Switch", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Hold over any shortcut to switch sets. Slide back to the screen edge to return.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box {
                        OutlinedButton(
                            onClick = { hoverMenuExpanded = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = selectedHoverSet?.name ?: "Off",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = "Choose Hover-Hold set",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        androidx.compose.material3.DropdownMenu(
                            expanded = hoverMenuExpanded,
                            onDismissRequest = { hoverMenuExpanded = false }
                        ) {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text("Off") },
                                trailingIcon = if (edge.radialHoverSwitchSetId == null) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null,
                                onClick = {
                                    onUpdateEdge(edge.copy(radialHoverSwitchSetId = null))
                                    hoverMenuExpanded = false
                                }
                            )
                            sets.filter { it.id != edge.assignedSetId }.forEach { set ->
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(set.name) },
                                    trailingIcon = if (edge.radialHoverSwitchSetId == set.id) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                    } else null,
                                    onClick = {
                                        onUpdateEdge(edge.copy(radialHoverSwitchSetId = set.id))
                                        hoverMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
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

        Card(shape = RoundedCornerShape(18.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Edge Handle Trigger Zone", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "Drag the thumbs on the bar to set the top & bottom trigger bounds. Add a 2nd zone to display both on the same bar with a gap in between.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                UnifiedTriggerZoneBar(
                    zone1Top = edge.handleTopFraction,
                    zone1Bottom = edge.handleBottomFraction,
                    zone2Enabled = edge.secondaryZoneEnabled,
                    zone2Top = edge.secondaryTopFraction,
                    zone2Bottom = edge.secondaryBottomFraction,
                    onZone1Change = { t, b ->
                        onUpdateSettings { cur ->
                            cur.withEdge(cur.edge(selectedSide).copy(handleTopFraction = t, handleBottomFraction = b))
                        }
                    },
                    onZone2Change = { t, b ->
                        onUpdateSettings { cur ->
                            cur.withEdge(cur.edge(selectedSide).copy(secondaryTopFraction = t, secondaryBottomFraction = b))
                        }
                    }
                )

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
                    label = "Bar Width (${edge.handleWidthDp} dp)",
                    value = edge.handleWidthDp.toFloat(),
                    range = 4f..36f,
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
