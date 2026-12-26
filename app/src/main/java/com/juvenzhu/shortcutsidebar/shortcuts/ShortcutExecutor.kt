package com.juvenzhu.shortcutsidebar.shortcuts

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import com.juvenzhu.shortcutsidebar.accessibility.SidebarAccessibilityService
import com.juvenzhu.shortcutsidebar.data.QuickToggleType
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SystemActionType

object ShortcutExecutor {

    @Volatile
    private var torchEnabled: Boolean = false

    fun execute(context: Context, item: ShortcutItem) {
        when (item) {
            is ShortcutItem.AppShortcut -> launchApp(context, item.packageName, item.label)
            is ShortcutItem.QuickToggleShortcut -> executeToggle(context, item.toggleType)
            is ShortcutItem.SystemActionShortcut -> executeSystemAction(context, item.actionType)
            is ShortcutItem.FolderShortcut -> Unit // Handled by overlay folder expansion
        }
    }

    fun launchApp(context: Context, packageName: String, label: String = packageName) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            runCatching { context.startActivity(intent) }
                .onFailure {
                    Toast.makeText(context, "Could not launch $label", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(context, "$label is not installed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun executeToggle(context: Context, toggle: QuickToggleType) {
        when (toggle) {
            QuickToggleType.FLASHLIGHT -> toggleFlashlight(context)
            QuickToggleType.WIFI_SETTINGS -> {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                } else {
                    Intent(Settings.ACTION_WIFI_SETTINGS)
                }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }.onFailure {
                    context.startActivity(
                        Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            QuickToggleType.BLUETOOTH_SETTINGS -> {
                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            }
            QuickToggleType.VOLUME_PANEL -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audio?.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
            }
            QuickToggleType.SOUND_MODE -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
                val nextMode = if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                    AudioManager.RINGER_MODE_VIBRATE
                } else {
                    AudioManager.RINGER_MODE_NORMAL
                }
                runCatching {
                    audio.ringerMode = nextMode
                    val msg = if (nextMode == AudioManager.RINGER_MODE_VIBRATE) "Vibrate mode" else "Ring mode"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }.onFailure {
                    audio.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                }
            }
            QuickToggleType.DO_NOT_DISTURB -> {
                openSettingsSafe(context, Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            }
            QuickToggleType.AUTO_ROTATE -> {
                openSettingsSafe(context, Settings.ACTION_DISPLAY_SETTINGS)
            }
            QuickToggleType.AIRPLANE_MODE -> {
                openSettingsSafe(context, Settings.ACTION_AIRPLANE_MODE_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
            }
            QuickToggleType.LOCATION -> {
                openSettingsSafe(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            }
            QuickToggleType.NFC -> {
                val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Settings.Panel.ACTION_NFC
                } else {
                    Settings.ACTION_NFC_SETTINGS
                }
                openSettingsSafe(context, action, Settings.ACTION_NFC_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS)
            }
            QuickToggleType.HOTSPOT -> {
                openSettingsSafe(context, "android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS)
            }
            QuickToggleType.DISPLAY_BRIGHTNESS -> {
                openSettingsSafe(context, Settings.ACTION_DISPLAY_SETTINGS)
            }
            QuickToggleType.BATTERY_SAVER -> {
                openSettingsSafe(context, Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS)
            }
            QuickToggleType.CAMERA -> {
                val intent = Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }.onFailure {
                    Toast.makeText(context, "No camera app found", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openSettingsSafe(context: Context, vararg actions: String) {
        for (action in actions) {
            val ok = runCatching {
                context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (ok) return
        }
        runCatching {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun toggleFlashlight(context: Context) {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        runCatching {
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return

            val next = !torchEnabled
            cm.setTorchMode(cameraId, next)
            torchEnabled = next
        }.onFailure {
            Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val now = android.os.SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_DOWN, keyCode, 0))
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun executeSystemAction(context: Context, action: SystemActionType) {
        when (action) {
            SystemActionType.MEDIA_PLAY_PAUSE -> {
                dispatchMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                return
            }
            SystemActionType.MEDIA_NEXT -> {
                dispatchMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                return
            }
            SystemActionType.MEDIA_PREVIOUS -> {
                dispatchMediaKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                return
            }
            SystemActionType.VOLUME_UP -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audio?.adjustVolume(AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                return
            }
            SystemActionType.VOLUME_DOWN -> {
                val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audio?.adjustVolume(AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                return
            }
            SystemActionType.VOICE_ASSISTANT -> {
                val intent = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }.onFailure {
                    Toast.makeText(context, "No voice assistant available", Toast.LENGTH_SHORT).show()
                }
                return
            }
            else -> Unit
        }
        val ok = SidebarAccessibilityService.performAction(action)
        if (!ok) {
            Toast.makeText(
                context,
                "Enable optional Accessibility in Shortcut Sidebar settings for ${action.displayName}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
