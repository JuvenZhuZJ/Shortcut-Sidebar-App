package com.juvenzhu.shortcutsidebar.accessibility

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import com.juvenzhu.shortcutsidebar.data.SystemActionType
import java.lang.ref.WeakReference

/**
 * Strictly opt-in Accessibility Service.
 *
 * Configured with android:canRetrieveWindowContent="false" so Android blocks this service
 * from ever inspecting screen content, text fields, or passwords.
 * It is ONLY used to invoke global navigation actions explicitly tapped by the user.
 */
class SidebarAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen content reading is disabled (canRetrieveWindowContent="false").
        // Only record foreground app package name for optional per-app Shortcut Set scenario rules.
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString()
            if (!pkg.isNullOrBlank() && pkg != packageName && pkg != "com.android.systemui") {
                lastForegroundPackage = pkg
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        instanceRef?.clear()
        instanceRef = null
        lastForegroundPackage = null
        super.onDestroy()
    }

    fun executeSystemAction(action: SystemActionType): Boolean {
        val globalAction = when (action) {
            SystemActionType.BACK -> GLOBAL_ACTION_BACK
            SystemActionType.HOME -> GLOBAL_ACTION_HOME
            SystemActionType.RECENTS -> GLOBAL_ACTION_RECENTS
            SystemActionType.NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
            SystemActionType.QUICK_SETTINGS -> GLOBAL_ACTION_QUICK_SETTINGS
            SystemActionType.POWER_DIALOG -> GLOBAL_ACTION_POWER_DIALOG
            SystemActionType.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_LOCK_SCREEN
                else return false
            }
            SystemActionType.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_TAKE_SCREENSHOT
                else return false
            }
            SystemActionType.ALL_APPS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GLOBAL_ACTION_ACCESSIBILITY_ALL_APPS
                else return false
            }
            SystemActionType.SPLIT_SCREEN -> GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN
            SystemActionType.DISMISS_SHADE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE
                else return false
            }
            SystemActionType.MEDIA_PLAY_PAUSE,
            SystemActionType.MEDIA_NEXT,
            SystemActionType.MEDIA_PREVIOUS,
            SystemActionType.VOLUME_UP,
            SystemActionType.VOLUME_DOWN,
            SystemActionType.VOICE_ASSISTANT -> return false
        }
        return performGlobalAction(globalAction)
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<SidebarAccessibilityService>? = null

        @Volatile
        var lastForegroundPackage: String? = null
            private set

        val isRunning: Boolean
            get() = instanceRef?.get() != null

        fun performAction(action: SystemActionType): Boolean {
            return instanceRef?.get()?.executeSystemAction(action) ?: false
        }
    }
}
