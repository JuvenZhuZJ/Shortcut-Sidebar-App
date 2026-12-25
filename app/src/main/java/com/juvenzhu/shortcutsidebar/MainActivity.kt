package com.juvenzhu.shortcutsidebar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.juvenzhu.shortcutsidebar.data.SettingsRepository
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.overlay.SidebarOverlayService
import com.juvenzhu.shortcutsidebar.ui.MainScreen
import com.juvenzhu.shortcutsidebar.ui.PermissionSnapshot
import com.juvenzhu.shortcutsidebar.ui.theme.ShortcutSidebarTheme
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = SettingsRepository.getInstance(this)

        setContent {
            ShortcutSidebarTheme {
                val settings by repository.settingsFlow.collectAsState(initial = SidebarSettings())
                var permissions by remember { mutableStateOf(readPermissions()) }

                // Auto-heal: if sidebar is enabled & permitted but service was stopped (e.g. after app update), restart it immediately
                LaunchedEffect(settings.serviceEnabled, permissions.overlayGranted) {
                    if (settings.serviceEnabled && permissions.overlayGranted && !SidebarOverlayService.isRunning) {
                        SidebarOverlayService.start(this@MainActivity)
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            permissions = readPermissions()
                            lifecycleScope.launch {
                                val current = repository.getSettings()
                                if (current.serviceEnabled &&
                                    PermissionHelper.hasOverlayPermission(this@MainActivity) &&
                                    !SidebarOverlayService.isRunning
                                ) {
                                    SidebarOverlayService.start(this@MainActivity)
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                MainScreen(
                    settings = settings,
                    permissions = permissions,
                    onUpdateSettings = { transform ->
                        lifecycleScope.launch {
                            repository.updateSettings(transform)
                        }
                    },
                    onToggleService = { enabled ->
                        lifecycleScope.launch {
                            repository.updateSettings { it.copy(serviceEnabled = enabled) }
                            if (enabled && PermissionHelper.hasOverlayPermission(this@MainActivity)) {
                                SidebarOverlayService.start(this@MainActivity)
                            } else {
                                SidebarOverlayService.stop(this@MainActivity)
                            }
                        }
                    },
                    onRefreshPermissions = {
                        permissions = readPermissions()
                    }
                )
            }
        }
    }

    private fun readPermissions(): PermissionSnapshot = PermissionSnapshot(
        overlayGranted = PermissionHelper.hasOverlayPermission(this),
        notificationsGranted = PermissionHelper.hasNotificationPermission(this),
        usageStatsGranted = PermissionHelper.hasUsageStatsPermission(this),
        accessibilityEnabled = PermissionHelper.isAccessibilityEnabled(this),
        batteryUnrestricted = PermissionHelper.isIgnoringBatteryOptimizations(this)
    )
}
