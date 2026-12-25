package com.juvenzhu.shortcutsidebar.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.juvenzhu.shortcutsidebar.data.SettingsRepository
import com.juvenzhu.shortcutsidebar.overlay.SidebarOverlayService
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isBoot = action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        val isPackageReplaced = action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!isBoot && !isPackageReplaced) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository.getInstance(context).getSettings()
                val shouldStart = settings.serviceEnabled &&
                    PermissionHelper.hasOverlayPermission(context) &&
                    (isPackageReplaced || settings.startOnBoot)
                if (shouldStart) {
                    SidebarOverlayService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
