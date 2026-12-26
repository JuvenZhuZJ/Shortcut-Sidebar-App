package com.juvenzhu.shortcutsidebar.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.juvenzhu.shortcutsidebar.MainActivity
import com.juvenzhu.shortcutsidebar.R
import com.juvenzhu.shortcutsidebar.data.EdgeConfig
import com.juvenzhu.shortcutsidebar.data.EdgeSide
import com.juvenzhu.shortcutsidebar.data.LayoutStyleConfig
import com.juvenzhu.shortcutsidebar.data.SettingsRepository
import com.juvenzhu.shortcutsidebar.data.ShortcutItem
import com.juvenzhu.shortcutsidebar.data.SidebarLayoutStyle
import com.juvenzhu.shortcutsidebar.data.SidebarSettings
import com.juvenzhu.shortcutsidebar.shortcuts.InstalledAppsProvider
import com.juvenzhu.shortcutsidebar.shortcuts.ShortcutExecutor
import com.juvenzhu.shortcutsidebar.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Persistent foreground overlay service managing up to 2 trigger zones per edge
 * and launching Grid Panel, Slim Dock, or Radial/Pie Menu on top of any app.
 */
class SidebarOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: SettingsRepository
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentSettings = SidebarSettings()
    /** Map of (EdgeSide, zoneIndex 0 or 1) -> EdgeHandleView */
    private val handleViews = mutableMapOf<Pair<EdgeSide, Int>, EdgeHandleView>()
    private var activeOverlayView: View? = null
    private var activeOverlayLp: WindowManager.LayoutParams? = null
    private var activeRadialView: RadialMenuView? = null
    private var activePanelController: PanelOverlayController? = null
    private var previewOverlayContainer: FrameLayout? = null
    private var previewRadialView: RadialMenuView? = null
    private var previewLayoutStyle: SidebarLayoutStyle? = null
    private var isLandscape = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = SettingsRepository.getInstance(this)
        isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        startAsForeground()
        isRunning = true
        activeInstance = this

        serviceScope.launch {
            repository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                if (!settings.serviceEnabled || !PermissionHelper.hasOverlayPermission(this@SidebarOverlayService)) {
                    stopSelf()
                    return@collectLatest
                }
                syncEdgeHandles()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (currentSettings.serviceEnabled) {
            syncEdgeHandles()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        dismissStylePreview()
        dismissActiveOverlay()
        syncEdgeHandles()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        isRunning = false
        dismissStylePreview()
        dismissActiveOverlay()
        removeAllHandles()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_sidebar)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun syncEdgeHandles() {
        if (!PermissionHelper.hasOverlayPermission(this)) {
            removeAllHandles()
            return
        }
        val hideForLandscape = currentSettings.autoHideLandscape && isLandscape

        val rightPalette = OverlayThemeResolver.resolve(this, currentSettings.styleFor(currentSettings.rightEdge.layoutStyle))
        val leftPalette = OverlayThemeResolver.resolve(this, currentSettings.styleFor(currentSettings.leftEdge.layoutStyle))

        syncZoneHandle(currentSettings.rightEdge, zoneIndex = 0, palette = rightPalette, hidden = hideForLandscape)
        syncZoneHandle(currentSettings.rightEdge, zoneIndex = 1, palette = rightPalette, hidden = hideForLandscape || !currentSettings.rightEdge.secondaryZoneEnabled)
        syncZoneHandle(currentSettings.leftEdge, zoneIndex = 0, palette = leftPalette, hidden = hideForLandscape)
        syncZoneHandle(currentSettings.leftEdge, zoneIndex = 1, palette = leftPalette, hidden = hideForLandscape || !currentSettings.leftEdge.secondaryZoneEnabled)
    }

    private fun syncZoneHandle(edge: EdgeConfig, zoneIndex: Int, palette: OverlayPalette, hidden: Boolean) {
        val key = edge.side to zoneIndex
        val existing = handleViews[key]
        if (!edge.enabled || hidden) {
            if (existing != null) {
                runCatching { windowManager.removeView(existing) }
                handleViews.remove(key)
            }
            return
        }

        val topFrac = if (zoneIndex == 0) edge.handleTopFraction else edge.secondaryTopFraction
        val bottomFrac = if (zoneIndex == 0) edge.handleBottomFraction else edge.secondaryBottomFraction
        val lp = buildHandleLayoutParams(edge, topFrac, bottomFrac)

        if (existing == null) {
            val view = EdgeHandleView(
                context = this,
                edgeConfig = edge,
                handleColor = palette.handleColor,
                hapticEnabled = currentSettings.hapticFeedback,
                onOpenTriggered = { cfg, rawY -> openSidebar(cfg, rawY) },
                onDragMove = { rx, ry ->
                    activeRadialView?.handleExternalDragMove(rx, ry)
                    activePanelController?.handleExternalDragMove(rx, ry)
                },
                onDragUp = { rx, ry, forceAutoFold ->
                    val radial = activeRadialView
                    val panel = activePanelController
                    if (radial != null) {
                        radial.handleExternalDragUp(rx, ry, forceAutoFold)
                        if (activeOverlayView != null) {
                            makeActiveOverlayTouchable()
                        }
                    } else if (panel != null) {
                        val shouldStayOpen = panel.handleExternalDragUp(rx, ry, forceAutoFold)
                        if (shouldStayOpen) {
                            makeActiveOverlayTouchable()
                        }
                    }
                }
            )
            runCatching {
                windowManager.addView(view, lp)
                handleViews[key] = view
            }
        } else {
            existing.updateConfig(edge, palette.handleColor, currentSettings.hapticFeedback)
            val currentLp = existing.layoutParams as? WindowManager.LayoutParams
            val geometryChanged = currentLp == null ||
                currentLp.width != lp.width ||
                currentLp.height != lp.height ||
                currentLp.y != lp.y ||
                currentLp.gravity != lp.gravity
            if (geometryChanged) {
                runCatching { windowManager.updateViewLayout(existing, lp) }
            }
        }
    }

    private fun buildHandleLayoutParams(edge: EdgeConfig, rawTopFrac: Float, rawBottomFrac: Float): WindowManager.LayoutParams {
        val dm = resources.displayMetrics
        val density = dm.density
        val screenHeightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.height()
        } else {
            dm.heightPixels
        }
        val widthPx = (edge.handleWidthDp.coerceIn(4, 36) * density).toInt()
        val topFrac = rawTopFrac.coerceIn(0f, 0.99f)
        val bottomFrac = rawBottomFrac.coerceIn(topFrac + 0.01f, 1f)
        val topY = (screenHeightPx * topFrac).toInt().coerceIn(0, screenHeightPx)
        val bottomY = (screenHeightPx * bottomFrac).toInt().coerceIn(topY, screenHeightPx)
        val minHeightPx = (6f * density).toInt().coerceAtLeast(1)
        val heightPx = (bottomY - topY).coerceIn(minHeightPx, screenHeightPx)

        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = (if (edge.side == EdgeSide.RIGHT) Gravity.END else Gravity.START) or Gravity.TOP
            x = 0
            y = topY.coerceAtMost((screenHeightPx - heightPx).coerceAtLeast(0))
        }
    }

    private fun currentScrimAlpha(): Int =
        if (currentSettings.dimScreenOnOpen) {
            (currentSettings.screenDimAmount.coerceIn(0f, 1f) * 255f).toInt()
        } else {
            0
        }

    private fun resolveItemsForSet(set: com.juvenzhu.shortcutsidebar.data.ShortcutSet): List<ShortcutItem> {
        return if (set.isRecentAppsSet) {
            InstalledAppsProvider.getRecentApps(this, set.recentAppsCount).map { app ->
                ShortcutItem.AppShortcut(
                    id = "recent_${app.packageName}",
                    packageName = app.packageName,
                    label = app.label
                )
            }
        } else {
            set.items
        }
    }

    private fun openSidebar(edge: EdgeConfig, anchorYRaw: Float) {
        dismissStylePreview()
        dismissActiveOverlay()
        val layoutStyleConfig = currentSettings.styleFor(edge.layoutStyle)
        val palette = OverlayThemeResolver.resolve(this, layoutStyleConfig)
        val scrimAlpha = currentScrimAlpha()
        val foregroundPkg = if (edge.enableScenarioAutoSwitch) {
            InstalledAppsProvider.getForegroundAppPackage(this)
        } else {
            null
        }
        val (resolvedSet, isAutoScenario) = currentSettings.resolveShortcutSet(edge, foregroundPkg)
        val resolvedItems = resolveItemsForSet(resolvedSet)

        // Long-hold always forwards drag while finger stays down, then makes touchable on release if stayOpenOnRelease is ON
        val handleForwardsDrag = true

        val secondarySet = currentSettings.findSetById(edge.radialHoverSwitchSetId)
            ?.takeIf { it.id != resolvedSet.id }
        val secondaryItems = secondarySet?.let { resolveItemsForSet(it) }.orEmpty()

        val overlayView: View = if (edge.layoutStyle == SidebarLayoutStyle.RADIAL_PIE) {
            RadialMenuView(
                context = this,
                side = edge.side,
                anchorYRaw = anchorYRaw,
                anchorToTouchPoint = true,
                primarySetName = resolvedSet.name,
                primaryItems = resolvedItems,
                recentItems = emptyList(),
                secondarySetName = if (secondaryItems.isNotEmpty()) secondarySet?.name else null,
                secondaryItems = secondaryItems,
                hoverSwitchDelayMs = edge.radialHoverSwitchDelayMs,
                stayOpenOnRelease = edge.stayOpenOnRelease,
                palette = palette,
                scrimAlpha = scrimAlpha,
                iconSizeDp = layoutStyleConfig.iconSizeDp,
                radialScale = layoutStyleConfig.radialScale,
                hapticEnabled = currentSettings.hapticFeedback,
                onItemSelected = { item ->
                    if (item is ShortcutItem.FolderShortcut) {
                        openFolderPanel(edge, item, anchorYRaw)
                    } else {
                        dismissActiveOverlay()
                        ShortcutExecutor.execute(this, item)
                    }
                },
                onDismiss = { dismissActiveOverlay() }
            ).also { activeRadialView = it }
        } else {
            val controller = SidebarPanelFactory.createPanelOverlay(
                context = this,
                edge = edge,
                anchorYRaw = anchorYRaw,
                items = resolvedItems,
                setName = resolvedSet.name,
                isAutoScenario = isAutoScenario,
                style = layoutStyleConfig,
                hapticFeedback = currentSettings.hapticFeedback,
                palette = palette,
                scrimAlpha = scrimAlpha,
                secondarySetName = if (secondaryItems.isNotEmpty()) secondarySet?.name else null,
                secondaryItems = secondaryItems,
                hoverSwitchDelayMs = edge.radialHoverSwitchDelayMs,
                onItemClicked = { item ->
                    dismissActiveOverlay()
                    ShortcutExecutor.execute(this, item)
                },
                onDismiss = { dismissActiveOverlay() }
            )
            activePanelController = controller
            controller.rootView
        }

        attachOverlayView(overlayView, initiallyNonTouchable = handleForwardsDrag)
    }

    private fun openFolderPanel(edge: EdgeConfig, folder: ShortcutItem.FolderShortcut, anchorYRaw: Float) {
        dismissActiveOverlay()
        val gridStyle = currentSettings.styleFor(SidebarLayoutStyle.GRID_PANEL)
        val palette = OverlayThemeResolver.resolve(this, gridStyle)
        val folderEdge = edge.copy(
            layoutStyle = SidebarLayoutStyle.GRID_PANEL,
            stayOpenOnRelease = true
        )
        val controller = SidebarPanelFactory.createPanelOverlay(
            context = this,
            edge = folderEdge,
            anchorYRaw = anchorYRaw,
            items = folder.items,
            setName = folder.label,
            isAutoScenario = false,
            style = gridStyle,
            hapticFeedback = currentSettings.hapticFeedback,
            palette = palette,
            scrimAlpha = currentScrimAlpha(),
            onItemClicked = { item ->
                dismissActiveOverlay()
                ShortcutExecutor.execute(this, item)
            },
            onDismiss = { dismissActiveOverlay() }
        )
        activePanelController = controller
        attachOverlayView(controller.rootView, initiallyNonTouchable = false)
    }

    private fun attachOverlayView(view: View, initiallyNonTouchable: Boolean) {
        // Never set FLAG_NOT_TOUCHABLE on TYPE_APPLICATION_OVERLAY: on Android 12+ AOSP clamps
        // FLAG_NOT_TOUCHABLE overlays to 0.80 alpha regardless of requested opacity.
        // Using FLAG_NOT_FOCUSABLE alone keeps EdgeHandleView's active drag stream uninterrupted
        // while rendering the sidebar at true 100% solid opacity.
        val baseFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val flags = if (initiallyNonTouchable) {
            baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        } else {
            baseFlags
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            alpha = 1.0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
        runCatching {
            windowManager.addView(view, lp)
            activeOverlayView = view
            activeOverlayLp = lp
        }
    }

    private fun makeActiveOverlayTouchable() {
        val view = activeOverlayView ?: return
        val lp = activeOverlayLp ?: return
        val desiredFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        if (lp.flags != desiredFlags) {
            lp.flags = desiredFlags
            runCatching { windowManager.updateViewLayout(view, lp) }
        }
    }

    private fun dismissActiveOverlay() {
        activeOverlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        activeOverlayView = null
        activeOverlayLp = null
        activeRadialView = null
        activePanelController = null
    }

    private fun showOrUpdatePreview(
        layout: SidebarLayoutStyle,
        style: LayoutStyleConfig,
        dimScreen: Boolean,
        dimAmount: Float
    ) {
        if (!PermissionHelper.hasOverlayPermission(this)) return

        val baseEdge = if (currentSettings.rightEdge.enabled) currentSettings.rightEdge else currentSettings.leftEdge
        val previewEdge = baseEdge.copy(layoutStyle = layout)
        val palette = OverlayThemeResolver.resolve(this, style)
        val scrimAlpha = if (dimScreen) (dimAmount.coerceIn(0f, 1f) * 255f).toInt() else 0

        if (layout == SidebarLayoutStyle.RADIAL_PIE &&
            previewLayoutStyle == SidebarLayoutStyle.RADIAL_PIE &&
            previewRadialView != null &&
            previewOverlayContainer != null
        ) {
            previewRadialView?.updateLiveStyle(palette, scrimAlpha, style.iconSizeDp, style.radialScale)
            return
        }

        val screenHeightPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.height()
        } else {
            resources.displayMetrics.heightPixels
        }
        val anchorYRaw = screenHeightPx * 0.28f
        val (resolvedSet, _) = currentSettings.resolveShortcutSet(previewEdge, null)
        val resolvedItems = resolveItemsForSet(resolvedSet)

        val childView: View = if (layout == SidebarLayoutStyle.RADIAL_PIE) {
            RadialMenuView(
                context = this,
                side = previewEdge.side,
                anchorYRaw = anchorYRaw,
                anchorToTouchPoint = true,
                primarySetName = resolvedSet.name,
                primaryItems = resolvedItems,
                recentItems = emptyList(),
                secondarySetName = null,
                secondaryItems = emptyList(),
                hoverSwitchDelayMs = previewEdge.radialHoverSwitchDelayMs,
                stayOpenOnRelease = true,
                palette = palette,
                scrimAlpha = scrimAlpha,
                iconSizeDp = style.iconSizeDp,
                radialScale = style.radialScale,
                hapticEnabled = false,
                onItemSelected = {},
                onDismiss = {}
            ).also { previewRadialView = it }
        } else {
            previewRadialView = null
            SidebarPanelFactory.createPanelOverlay(
                context = this,
                edge = previewEdge,
                anchorYRaw = anchorYRaw,
                items = resolvedItems,
                setName = resolvedSet.name,
                isAutoScenario = false,
                style = style,
                hapticFeedback = false,
                palette = palette,
                scrimAlpha = scrimAlpha,
                animateEntry = false,
                onItemClicked = {},
                onDismiss = {}
            ).rootView
        }

        val container = previewOverlayContainer ?: FrameLayout(this).also { frame ->
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                alpha = 1.0f
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    fitInsetsTypes = 0
                }
            }
            runCatching {
                windowManager.addView(frame, lp)
                previewOverlayContainer = frame
            }
        }

        container.removeAllViews()
        container.addView(
            childView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        previewLayoutStyle = layout
    }

    private fun dismissStylePreview() {
        previewOverlayContainer?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        previewOverlayContainer = null
        previewRadialView = null
        previewLayoutStyle = null
    }

    private fun removeAllHandles() {
        handleViews.values.forEach { view ->
            runCatching { windowManager.removeView(view) }
        }
        handleViews.clear()
    }

    companion object {
        private const val CHANNEL_ID = "shortcut_sidebar_overlay_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_STOP = "com.juvenzhu.shortcutsidebar.ACTION_STOP"

        @Volatile
        private var activeInstance: SidebarOverlayService? = null

        @Volatile
        var isRunning: Boolean = false
            private set

        fun showOrUpdateStylePreview(
            layout: SidebarLayoutStyle,
            style: LayoutStyleConfig,
            dimScreen: Boolean,
            dimAmount: Float
        ) {
            val svc = activeInstance ?: return
            svc.serviceScope.launch {
                svc.showOrUpdatePreview(layout, style, dimScreen, dimAmount)
            }
        }

        fun hideStylePreview() {
            val svc = activeInstance ?: return
            svc.serviceScope.launch {
                svc.dismissStylePreview()
            }
        }

        fun start(context: Context) {
            val intent = Intent(context, SidebarOverlayService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, SidebarOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
