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
        // Intentionally empty: we never read or process accessibility events.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        instanceRef?.clear()
        instanceRef = null
        super.onDestroy()
    }

    fun executeSystemAction(action: SystemActionType): Boolean {
        val globalAction = when (action) {
            SystemActionType.BACK -> GLOBAL_ACTION_BACK
            SystemActionType.HOME -> GLOBAL_ACTION_HOME
            SystemActionType.RECENTS -> GLOBAL_ACTION_RECENTS
            SystemActionType.NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
            SystemActionType.LOCK_SCREEN -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_LOCK_SCREEN
                else return false
            }
            SystemActionType.SCREENSHOT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) GLOBAL_ACTION_TAKE_SCREENSHOT
                else return false
            }
        }
        return performGlobalAction(globalAction)
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<SidebarAccessibilityService>? = null

        val isRunning: Boolean
            get() = instanceRef?.get() != null

        fun performAction(action: SystemActionType): Boolean {
            return instanceRef?.get()?.executeSystemAction(action) ?: false
        }
    }
}
