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
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository.getInstance(context).getSettings()
                if (settings.startOnBoot && settings.serviceEnabled && PermissionHelper.hasOverlayPermission(context)) {
                    SidebarOverlayService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
