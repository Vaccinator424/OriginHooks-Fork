package com.originhooks.app.xposed.handlers

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.TextView
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.lang.ref.WeakReference
import java.util.Collections
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Based on Z10-Vip MusicCoverFlipHook (GPL-3.0, Copyright (C) 2026 minhkhoi1516).
 * Modified for OriginHooks: FeatureRegistry toggle, libxposed API 102 hooks, standalone media helpers.
 *
 * Music Island 3D cover flip:
 *  - flips the album cover with a wobble when the track changes or next/prev is pressed;
 *  - routes transport buttons to the third-party MediaController actually shown on the island;
 *  - refreshes the big expanded card with real artwork for third-party players.
 */
class MusicCoverFlipHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) : MusicCoverFlipCompat {
    private val enabledKey =
        HookPreferences.featureEnabledKey(FeatureRegistry.FEATURE_ISLAND_MUSIC_COVER_FLIP)

    @Volatile
    private var enabled: Boolean = false

    private val hookedLoaders: MutableSet<ClassLoader> =
        Collections.newSetFromMap(ConcurrentHashMap())
    private val hookedClasses: MutableSet<Class<*>> =
        Collections.newSetFromMap(ConcurrentHashMap())

    override fun install(classLoader: ClassLoader) {
        reloadConfig()
        if (hookedLoaders.add(classLoader)) {
            hookImageViewSetters(ImageView::class.java)
            val widgetCls = findClass(classLoader, CLASS_ISLAND_MUSIC_WIDGET)
            val targetCls = findClass(classLoader, CLASS_ISLAND_MUSIC_GLIDE_TARGET)
            val panelCls = findClass(classLoader, CLASS_MUSIC_CONTROL_PANEL)
            widgetCls?.let { hookIslandMusicWidget(it) }
            targetCls?.let { hookGlideTarget(it) }
            panelCls?.let { hookControlPanel(it) }
            module.log(
                Log.INFO,
                TAG,
                "Installed MusicCoverFlipHook (enabled=$enabled, widget=${widgetCls != null}, " +
                    "glide=${targetCls != null}, panel=${panelCls != null})",
            )

        // SystemUIPlugin side: discover remote IslandMusicWidget instances via RemoteMusicManager
        runCatching {
            val remoteMgr = findClass(classLoader, CLASS_REMOTE_MUSIC_MANAGER) ?: return@runCatching
            if (hookedClasses.add(remoteMgr)) {
                remoteMgr.declaredMethods.filter { it.name == "getIslandMusicWidget" }.forEach { m ->
                    m.isAccessible = true
                    module.hook(m)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            val res = chain.proceed()
                            val v = res as? View
                            if (v != null) {
                                currentWidgetRef = WeakReference(v)
                                hookIslandMusicWidget(v.javaClass)
                            }
                            res
                        }
                }
                module.log(Log.INFO, TAG, "hooked RemoteMusicManager.getIslandMusicWidget")
            }
        }
        }
    }

    override fun onRemotePrefsChanged(key: String?) {
        if (key != null && key != enabledKey) return
        val previous = enabled
        reloadConfig()
        if (previous != enabled) {
            if (!enabled) {
                resetFlipState(currentWidgetRef?.get())
                module.log(Log.INFO, TAG, "MusicCoverFlip enabled=$enabled")
            } else {
                module.log(Log.INFO, TAG, "MusicCoverFlip enabled=$enabled")
            }
        }
    }

    private fun reloadConfig() {
        enabled = runCatching {
            prefsProvider()?.getBoolean(enabledKey, false) == true
        }.getOrDefault(false)
    }

    override fun cleanupForHotReload() {
        cancelActiveAnimators()
        val cover = currentCoverRef?.get()
        safetyTimeoutRunnable?.let { cover?.removeCallbacks(it) }
        safetyTimeoutRunnable = null
        flipState = STATE_IDLE
        pendingBitmap = null
        pendingDrawable = null
        pendingResId = 0
        hasPendingCover = false
    }

    private fun findClass(classLoader: ClassLoader, name: String): Class<*>? =
        runCatching { Class.forName(name, false, classLoader) }.getOrNull()

    private fun hookMethod(
        cls: Class<*>,
        name: String,
        params: Array<Class<*>> = emptyArray(),
        before: ((XposedInterface.Chain) -> Boolean)? = null,
        after: ((XposedInterface.Chain) -> Unit)? = null,
    ): Boolean {
        val m = cls.declaredMethods.firstOrNull {
            it.name == name && it.parameterTypes.contentEquals(params)
        } ?: return false
        return runCatching {
            m.isAccessible = true
            module.hook(m)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                .intercept { chain ->
                    if (before != null) {
                        val skip = runCatching { before(chain) }.getOrDefault(false)
                        if (skip) return@intercept null
                    }
                    val res = chain.proceed()
                    if (after != null) runCatching { after(chain) }
                    res
                }
            true
        }.getOrElse { err ->
            module.log(Log.WARN, TAG, "hook ${cls.simpleName}.$name failed: ${err.message}")
            false
        }
    }

    @Synchronized
    private fun hookIslandMusicWidget(cls: Class<*>) {
        if (!hookedClasses.add(cls)) return
        var count = 0
        if (hookMethod(cls, "onPlayPauseClicked", before = { chain ->
                if (!enabled) return@hookMethod false
                redirectTransportStatus(chain.thisObject, 0) != 0
            })
        ) count++
        if (hookMethod(cls, "onPlayNextClicked", before = { chain ->
                if (!enabled) return@hookMethod false
                val st = redirectTransportStatus(chain.thisObject, 1)
                if (st != 2) handleButtonTrackSwitch(chain.thisObject, 1)
                st != 0
            })
        ) count++
        if (hookMethod(cls, "onPlayPrevClicked", before = { chain ->
                if (!enabled) return@hookMethod false
                val st = redirectTransportStatus(chain.thisObject, -1)
                if (st != 2) handleButtonTrackSwitch(chain.thisObject, -1)
                st != 0
            })
        ) count++
        if (hookMethod(
                cls,
                "updateAlbumPath",
                arrayOf(String::class.java),
                before = { chain ->
                    if (enabled) {
                        runCatching { onTrackOrAlbumChanged(chain.thisObject, chain.getArg(0) as? String) }
                    }
                    false
                },
                after = { chain ->
                    if (enabled) runCatching { scheduleFallbackCover(chain.thisObject) }
                },
            )
        ) count++
        if (hookMethod(
                cls,
                "onMusicCardShowingStateChange",
                arrayOf(Boolean::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!),
                after = { chain ->
                    if (enabled) {
                        val isShow = chain.getArg(0) as? Boolean ?: false
                        if (isShow) {
                            onIslandCardOpened(chain.thisObject)
                            scheduleFallbackCover(chain.thisObject)
                        } else {
                            islandExpanded = false
                            resetFlipState(chain.thisObject)
                        }
                    }
                },
            )
        ) count++
        if (hookMethod(cls, "initView", after = { chain ->
                if (!enabled) return@hookMethod
                runCatching {
                    val widgetObj = chain.thisObject
                    if (widgetObj is View) currentWidgetRef = WeakReference(widgetObj)
                    val cover = field(widgetObj, "albumImageView") as? ImageView
                    if (cover != null) {
                        currentCoverRef = WeakReference(cover)
                        hookImageViewSetters(ImageView::class.java)
                    }
                    val trackTv = field(widgetObj, "trackNameText") as? View
                    if (trackTv != null) {
                        currentTrackTvRef = WeakReference(trackTv)
                        hookTextViewSetText()
                    }
                }
            })
        ) count++
        module.log(
            Log.INFO,
            TAG,
            "hooked ${cls.simpleName} ($count methods, flip controls + artwork sync)",
        )
    }

    @Synchronized
    private fun hookGlideTarget(cls: Class<*>) {
        if (!hookedClasses.add(cls)) return
        hookMethod(
            cls,
            "d",
            arrayOf(Bitmap::class.java),
            before = { chain ->
                if (!enabled) return@hookMethod false
                val cover = currentCoverRef?.get() ?: return@hookMethod false
                val bmp = chain.getArg(0) as? Bitmap
                handleIncomingCover(cover, bmp, null, 0)
            },
        )
    }

    @Synchronized
    private fun hookControlPanel(cls: Class<*>) {
        if (!hookedClasses.add(cls)) return
        hookMethod(cls, "onNextItemClick", before = { chain ->
            if (!enabled) return@hookMethod false
            val widget = findParentWidget(chain.thisObject as? View)
            val st = if (widget != null) redirectTransportStatus(widget, 1) else 0
            if (st != 2) handleButtonTrackSwitch(widget, 1)
            st != 0
        })
        hookMethod(cls, "onPreItemClick", before = { chain ->
            if (!enabled) return@hookMethod false
            val widget = findParentWidget(chain.thisObject as? View)
            val st = if (widget != null) redirectTransportStatus(widget, -1) else 0
            if (st != 2) handleButtonTrackSwitch(widget, -1)
            st != 0
        })
        hookMethod(cls, "onPlayControlClick", before = { chain ->
            if (!enabled) return@hookMethod false
            val widget = findParentWidget(chain.thisObject as? View)
            widget != null && redirectTransportStatus(widget, 0) != 0
        })
        module.log(Log.INFO, TAG, "hooked ${cls.simpleName}")
    }

    @Synchronized
    private fun hookTextViewSetText() {
        if (!hookedClasses.add(TextView::class.java)) return
        hookMethod(
            TextView::class.java,
            "setText",
            arrayOf(CharSequence::class.java),
            after = { chain ->
                if (!enabled) return@hookMethod
                val trackedTv = currentTrackTvRef?.get() ?: return@hookMethod
                if (trackedTv !== chain.thisObject) return@hookMethod
                val widgetObj = currentWidgetRef?.get() ?: return@hookMethod
                onTrackOrAlbumChanged(widgetObj, null)
            },
        )
    }

    @Synchronized
    private fun hookImageViewSetters(cls: Class<*>) {
        if (!hookedClasses.add(cls)) return
        hookMethod(
            cls,
            "setImageBitmap",
            arrayOf(Bitmap::class.java),
            before = { chain ->
                if (!enabled || flipState == STATE_IDLE) return@hookMethod false
                handleIncomingCover(chain.thisObject, chain.getArg(0) as? Bitmap, null, 0)
            },
        )
        hookMethod(
            cls,
            "setImageDrawable",
            arrayOf(Drawable::class.java),
            before = { chain ->
                if (!enabled || flipState == STATE_IDLE) return@hookMethod false
                handleIncomingCover(chain.thisObject, null, chain.getArg(0) as? Drawable, 0)
            },
        )
        hookMethod(
            cls,
            "setImageResource",
            arrayOf(Int::class.javaPrimitiveType!!),
            before = { chain ->
                if (!enabled || flipState == STATE_IDLE) return@hookMethod false
                val resId = chain.getArg(0) as? Int ?: 0
                handleIncomingCover(chain.thisObject, null, null, resId)
            },
        )
    }

    private fun field(obj: Any?, name: String): Any? {
        var c = obj?.javaClass ?: return null
        while (c != null && c != Any::class.java) {
            try {
                val f = c.getDeclaredField(name)
                f.isAccessible = true
                return f.get(obj)
            } catch (_: Throwable) {
            }
            c = c.superclass
        }
        return null
    }

    private fun handleIncomingCover(targetView: Any?, bitmap: Bitmap?, drawable: Drawable?, resId: Int): Boolean {
        if (applyingPendingCover) return false
        val coverView = currentCoverRef?.get() ?: return false
        if (targetView !== coverView) return false
        if (flipState == STATE_EXITING) {
            pendingBitmap = bitmap
            pendingDrawable = drawable
            pendingResId = resId
            hasPendingCover = true
            return true
        } else if (flipState == STATE_WAITING_AT_90) {
            pendingBitmap = bitmap
            pendingDrawable = drawable
            pendingResId = resId
            hasPendingCover = true
            coverView.post { applyPendingCoverAndLaunchEnter() }
            return true
        }
        return false
    }

    /** Third-party apps give no album path: paint their real media artwork on the expanded card. */
    fun scheduleFallbackCover(widgetObj: Any?) {
        if (widgetObj == null) return
        try {
            val cover = field(widgetObj, "albumImageView") as? ImageView ?: return
            var pkg = field(widgetObj, "mPackageName") as? String
            if (pkg.isNullOrEmpty()) pkg = lastIslandPkg
            if (pkg.isNullOrEmpty() || pkg.startsWith("com.android.bbkmusic") || pkg.startsWith("com.vivo.")) {
                return
            }
            lastIslandPkg = pkg
            val artPkg = pkg
            fallbackCoverRunnable?.let { old ->
                fallbackCoverRef?.get()?.removeCallbacks(old)
            }
            val attempts = intArrayOf(0)
            val r = object : Runnable {
                override fun run() {
                    try {
                        if (!cover.isAttachedToWindow) return
                        if (flipState != STATE_IDLE) {
                            if (attempts[0]++ < 12) cover.postDelayed(this, 150L)
                            return
                        }
                        val art = getMediaArt(cover.context, artPkg)
                        if (art == null || art.isRecycled) return
                        val current = cover.drawable
                        if (current is BitmapDrawable) {
                            val shown = current.bitmap
                            if (shown === art || (shown != null && !shown.isRecycled &&
                                    bitmapFingerprint(shown) == bitmapFingerprint(art))
                            ) {
                                return
                            }
                        }
                        applyingPendingCover = true
                        try {
                            cover.setImageBitmap(art)
                        } finally {
                            applyingPendingCover = false
                        }
                    } catch (_: Throwable) {
                    }
                }
            }
            fallbackCoverRunnable = r
            fallbackCoverRef = WeakReference(cover)
            cover.postDelayed(r, 150L)
            cover.postDelayed(r, 850L)
            cover.postDelayed(r, 1900L)
        } catch (_: Throwable) {
        }
    }

    private fun handleButtonTrackSwitch(widgetObj: Any?, direction: Int) {
        if (!enabled || widgetObj == null) return
        try {
            val widgetView = widgetObj as? View ?: return
            currentWidgetRef = WeakReference(widgetView)
            val coverView = getCoverView(widgetObj) ?: return
            currentCoverRef = WeakReference(coverView)
            pendingDirection = direction
            start3DFlipWithWobble(coverView, direction)
        } catch (t: Throwable) {
            module.log(Log.WARN, TAG, "handleButtonTrackSwitch error: ${t.message}")
        }
    }

    private fun onIslandCardOpened(widgetObj: Any?) {
        islandExpanded = true
        islandOpenTime = SystemClock.uptimeMillis()
        pendingDirection = 0
        lastKnownTrackKey = getTrackKey(widgetObj)
        if (widgetObj is View) currentWidgetRef = WeakReference(widgetObj)
        resetFlipState(widgetObj)
        schedulePlayStateSync(widgetObj, 250L)
    }

    private fun onTrackOrAlbumChanged(widgetObj: Any?, newAlbumPath: String?) {
        if (widgetObj == null) return
        try {
            var currentKey = getTrackKey(widgetObj)
            if (!newAlbumPath.isNullOrEmpty()) {
                currentKey = "$currentKey|||p:$newAlbumPath"
            }
            if (lastKnownTrackKey == null) {
                lastKnownTrackKey = currentKey
            } else if (currentKey != lastKnownTrackKey) {
                lastKnownTrackKey = currentKey
                if (flipState == STATE_IDLE) {
                    val now = SystemClock.uptimeMillis()
                    if (islandExpanded && now - islandOpenTime >= 3500 &&
                        isWidgetExpandedAndVisible(widgetObj)
                    ) {
                        val coverView = getCoverView(widgetObj)
                        if (coverView != null) start3DFlipWithWobble(coverView, 1)
                    }
                }
            }
            scheduleFallbackCover(widgetObj)
        } catch (t: Throwable) {
            module.log(Log.WARN, TAG, "onTrackOrAlbumChanged error: ${t.message}")
        }
    }

    private fun getWidgetPackage(widgetObj: Any?): String? {
        val v = field(widgetObj, "mPackageName") as? String
        if (!v.isNullOrEmpty()) {
            lastIslandPkg = v
            return v
        }
        return lastIslandPkg
    }

    private fun isRomMusicPackage(pkg: String?): Boolean {
        return pkg.isNullOrEmpty() ||
            pkg.startsWith("com.android.bbkmusic") ||
            pkg.startsWith("com.vivo.")
    }

    private fun findLiveController(widgetObj: Any?, pkg: String?): MediaController? {
        val ctx = (widgetObj as? View)?.context
        return findMediaControllerForPackage(ctx, pkg)
    }

    private fun isControllerPlaying(mc: MediaController): Boolean {
        return try {
            val ps = mc.playbackState ?: return false
            when (ps.state) {
                PlaybackState.STATE_PLAYING,
                PlaybackState.STATE_BUFFERING,
                PlaybackState.STATE_FAST_FORWARDING,
                PlaybackState.STATE_REWINDING,
                -> true
                else -> false
            }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * @return 0 = let ROM handle, 1 = redirected cleanly, 2 = debounced duplicate (swallow).
     */
    private fun redirectTransportStatus(widgetObj: Any?, action: Int): Int {
        return try {
            val pkg = getWidgetPackage(widgetObj)
            if (isRomMusicPackage(pkg)) return 0
            val now = SystemClock.uptimeMillis()
            if (action == lastTransportAction && now - lastTransportMs < TRANSPORT_DEBOUNCE_MS) {
                return 2
            }
            val mc = findLiveController(widgetObj, pkg) ?: return 0
            val tc = mc.transportControls ?: return 0
            lastTransportMs = now
            lastTransportAction = action
            when {
                action > 0 -> tc.skipToNext()
                action < 0 -> tc.skipToPrevious()
                isControllerPlaying(mc) -> tc.pause()
                else -> tc.play()
            }
            schedulePlayStateSync(widgetObj, 400L)
            1
        } catch (t: Throwable) {
            module.log(Log.WARN, TAG, "redirectTransport error: ${t.message}")
            0
        }
    }

    private fun syncPlayState(widgetObj: Any?) {
        try {
            val pkg = getWidgetPackage(widgetObj)
            if (isRomMusicPackage(pkg)) return
            val panel = field(widgetObj, "musicControlPanelView") ?: return
            val mc = findLiveController(widgetObj, pkg) ?: return
            val playing = isControllerPlaying(mc)
            val white = field(panel, "isTextWhite")
            val textWhite = white is Boolean && white
            val m = panel.javaClass.getMethod(
                "setIsPlayingForCard",
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            )
            m.invoke(panel, playing, textWhite)
        } catch (t: Throwable) {
            module.log(Log.WARN, TAG, "syncPlayState error: ${t.message}")
        }
    }

    private fun schedulePlayStateSync(widgetObj: Any?, delayMs: Long) {
        val view = widgetObj as? View ?: return
        view.postDelayed({ syncPlayState(view) }, delayMs)
    }

    private fun findParentWidget(childView: View?): Any? {
        if (childView == null) return currentWidgetRef?.get()
        var p: ViewParent? = childView.parent
        while (p != null) {
            if (p.javaClass.name.contains("IslandMusicWidget")) return p
            p = p.parent
        }
        return currentWidgetRef?.get() ?: childView.rootView
    }

    private fun getCoverView(widgetObj: Any?): ImageView? {
        if (widgetObj == null) return currentCoverRef?.get()
        try {
            val cover = field(widgetObj, "albumImageView") as? ImageView
            if (cover != null) {
                currentCoverRef = WeakReference(cover)
                return cover
            }
        } catch (_: Throwable) {
        }
        if (widgetObj is View) {
            val found = findFirstImageView(widgetObj)
            if (found != null) {
                currentCoverRef = WeakReference(found)
                return found
            }
        }
        return currentCoverRef?.get()
    }

    private fun findFirstImageView(view: View): ImageView? {
        if (view is ImageView) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstImageView(view.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun getTrackKey(widgetObj: Any?): String {
        if (widgetObj == null) return ""
        return try {
            val track = field(widgetObj, "mTrackName") as? String ?: ""
            val artist = field(widgetObj, "mArtistName") as? String ?: ""
            val path = field(widgetObj, "albumImagePath") as? String ?: ""
            val id = field(widgetObj, "mMusicId") as? String ?: ""
            "$track:::$artist:::$path:::$id"
        } catch (_: Throwable) {
            ""
        }
    }

    private fun isWidgetExpandedAndVisible(widgetObj: Any?): Boolean {
        if (widgetObj == null) return false
        return try {
            val v = widgetObj as? View ?: return false
            if (!v.isShown || v.visibility != View.VISIBLE) return false
            val isShow = field(widgetObj, "mIsShow")
            if (isShow is Boolean) isShow else true
        } catch (_: Throwable) {
            false
        }
    }

    private fun cancelActiveAnimators() {
        currentExitAnimator?.let {
            runCatching { it.cancel() }
            currentExitAnimator = null
        }
        currentEnterAnimator?.let {
            runCatching { it.cancel() }
            currentEnterAnimator = null
        }
    }

    fun start3DFlipWithWobble(coverView: ImageView?, direction: Int) {
        if (coverView == null) return
        coverView.post {
            try {
                cancelActiveAnimators()
                safetyTimeoutRunnable?.let {
                    coverView.removeCallbacks(it)
                    safetyTimeoutRunnable = null
                }
                var density = coverView.resources.displayMetrics.density
                if (density <= 0f) density = 1f
                coverView.cameraDistance = 4800f * density
                coverView.rotation = 0f
                (coverView.parent as? ViewGroup)?.let {
                    it.clipChildren = false
                    it.clipToPadding = false
                }
                val w = coverView.width
                val h = coverView.height
                if (w > 0 && h > 0) {
                    coverView.pivotX = w * 0.5f
                    coverView.pivotY = h * 0.5f
                }
                currentCoverRef = WeakReference(coverView)
                pendingDirection = direction
                pendingBitmap = null
                pendingDrawable = null
                pendingResId = 0
                hasPendingCover = false
                flipState = STATE_EXITING
                val dirFactor = if (direction > 0) 1f else -1f
                val exitTargetRotationY = 90f * dirFactor
                val exitAnim = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 200L
                    interpolator = AccelerateInterpolator(1.2f)
                    addUpdateListener { animation ->
                        val t = animation.animatedValue as Float
                        coverView.rotationY = exitTargetRotationY * t
                        val scale = 1f - 0.08f * t
                        coverView.scaleX = scale
                        coverView.scaleY = scale
                        coverView.alpha = 1f - 0.15f * t
                    }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            currentExitAnimator = null
                            coverView.rotationY = exitTargetRotationY
                            if (hasPendingCover) {
                                applyPendingCoverAndLaunchEnter()
                                return
                            }
                            flipState = STATE_WAITING_AT_90
                            val r = Runnable {
                                if (flipState == STATE_WAITING_AT_90) {
                                    applyPendingCoverAndLaunchEnter()
                                }
                            }
                            safetyTimeoutRunnable = r
                            coverView.postDelayed(r, 900L)
                        }
                    })
                }
                currentExitAnimator = exitAnim
                exitAnim.start()
            } catch (t: Throwable) {
                module.log(Log.WARN, TAG, "start3DFlip run error: ${t.message}")
            }
        }
    }

    private fun applyPendingCoverAndLaunchEnter() {
        val coverView = currentCoverRef?.get()
        if (coverView == null) {
            flipState = STATE_IDLE
            return
        }
        safetyTimeoutRunnable?.let {
            coverView.removeCallbacks(it)
            safetyTimeoutRunnable = null
        }
        applyingPendingCover = true
        try {
            val bmp = pendingBitmap
            val drw = pendingDrawable
            val res = pendingResId
            if (bmp != null) {
                coverView.setImageBitmap(bmp)
            } else if (drw != null) {
                coverView.setImageDrawable(drw)
            } else if (res != 0) {
                coverView.setImageResource(res)
            }
        } catch (_: Throwable) {
        } finally {
            applyingPendingCover = false
            pendingBitmap = null
            pendingDrawable = null
            pendingResId = 0
            hasPendingCover = false
        }
        val dirFactor = if (pendingDirection != 0 && pendingDirection <= 0) -1f else 1f
        val enterStartRotationY = -dirFactor * 90f
        completeEnterWithWobble(coverView, enterStartRotationY, dirFactor)
    }

    fun completeEnterWithWobble(coverView: ImageView?, startAngleY: Float, dirFactor: Float) {
        if (coverView == null) {
            flipState = STATE_IDLE
            return
        }
        coverView.post {
            try {
                flipState = STATE_ENTERING
                coverView.rotationY = startAngleY
                coverView.rotation = 0f
                coverView.scaleX = 0.92f
                coverView.scaleY = 0.92f
                coverView.alpha = 0.85f
                val overshootY = -startAngleY * 0.052f
                val enterAnim = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 340L
                    interpolator = LinearInterpolator()
                    addUpdateListener { animation ->
                        val t = animation.animatedValue as Float
                        val rotY: Float
                        val scale: Float
                        val alpha: Float
                        if (t < 0.45f) {
                            val ease = (1.0 - Math.pow((1.0 - t / 0.45f).toDouble(), 2.2)).toFloat()
                            rotY = startAngleY * (1f - ease) + overshootY * ease
                            scale = 0.92f + 0.1f * ease
                            alpha = 0.85f + 0.15f * ease
                        } else {
                            val p = (t - 0.45f) / 0.55f
                            val decay = Math.exp((p * -4.5).toDouble()).toFloat()
                            val wave = Math.cos((p * 2.2 * Math.PI).toDouble()).toFloat()
                            rotY = overshootY * decay * wave
                            scale = 1f + 0.02f * decay *
                                Math.cos((p * 2.5 * Math.PI).toDouble()).toFloat()
                            alpha = 1f
                        }
                        coverView.rotationY = rotY
                        coverView.rotation = 0f
                        coverView.scaleX = scale
                        coverView.scaleY = scale
                        coverView.alpha = alpha
                    }
                    addListener(object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: Animator) {
                            currentEnterAnimator = null
                            flipState = STATE_IDLE
                            coverView.rotationY = 0f
                            coverView.rotation = 0f
                            coverView.scaleX = 1f
                            coverView.scaleY = 1f
                            coverView.alpha = 1f
                        }
                    })
                }
                currentEnterAnimator = enterAnim
                enterAnim.start()
            } catch (t: Throwable) {
                module.log(Log.WARN, TAG, "completeEnterWithWobble error: ${t.message}")
                flipState = STATE_IDLE
            }
        }
    }

    fun resetFlipState(widgetObj: Any?) {
        try {
            cancelActiveAnimators()
            safetyTimeoutRunnable?.let { r ->
                currentCoverRef?.get()?.removeCallbacks(r)
                safetyTimeoutRunnable = null
            }
            getCoverView(widgetObj)?.let { cover ->
                cover.rotationY = 0f
                cover.rotation = 0f
                cover.scaleX = 1f
                cover.scaleY = 1f
                cover.alpha = 1f
            }
            flipState = STATE_IDLE
            pendingBitmap = null
            pendingDrawable = null
            pendingResId = 0
            hasPendingCover = false
            pendingDirection = 0
        } catch (_: Throwable) {
        }
    }

    // ── Media artwork helpers (standalone, no dependency on MusicIslandHook internals) ──

    private fun findMediaControllerForPackage(ctx: Context?, pkg: String?): MediaController? {
        if (pkg.isNullOrEmpty()) return null
        var context = ctx
        if (context == null) {
            context = runCatching {
                val at = Class.forName("android.app.ActivityThread")
                (at.getMethod("currentApplication").invoke(null) as? Context)?.applicationContext
            }.getOrNull()
        }
        context ?: return null
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
        var sessions = runCatching { msm.getActiveSessions(null) }.getOrNull()
        if (sessions.isNullOrEmpty()) {
            sessions = runCatching {
                msm.getActiveSessions(ComponentName(context, NotificationListenerService::class.java))
            }.getOrNull()
        }
        if (sessions.isNullOrEmpty()) return null
        val basePkg = pkg.substringBefore(':').lowercase(Locale.ROOT)
        for (mc in sessions) {
            val mcPkg = mc?.packageName?.lowercase(Locale.ROOT) ?: continue
            if (mcPkg == basePkg || mcPkg.startsWith("$basePkg:")) return mc
        }
        return null
    }

    private fun getMediaArt(ctx: Context?, pkg: String?): Bitmap? {
        return try {
            val p = pkg ?: lastIslandPkg ?: return null
            val mc = findMediaControllerForPackage(ctx, p) ?: return null
            val md = mc.metadata ?: return null
            extractArt(md, ctx)
        } catch (_: Throwable) {
            null
        }
    }

    private fun extractArt(md: MediaMetadata, context: Context?): Bitmap? {
        val keys = arrayOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART,
            MediaMetadata.METADATA_KEY_ART,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON,
        )
        for (k in keys) {
            val b = runCatching { md.getBitmap(k) }.getOrNull()
            if (b != null && !b.isRecycled && b.width > 8) return b
        }
        var ctx = context
        if (ctx == null) {
            ctx = runCatching {
                val at = Class.forName("android.app.ActivityThread")
                (at.getMethod("currentApplication").invoke(null) as? Context)?.applicationContext
            }.getOrNull()
        }
        ctx ?: return null
        val uriKeys = arrayOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART_URI,
            MediaMetadata.METADATA_KEY_ART_URI,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI,
        )
        for (k in uriKeys) {
            val u = runCatching { md.getString(k) }.getOrNull()
            if (u.isNullOrEmpty()) continue
            val uri = Uri.parse(u)
            val sch = uri.scheme
            if (sch == null || (sch != "content" && sch != "file" && sch != "android.resource")) continue
            try {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    val b = BitmapFactory.decodeStream(input, null, opts)
                    if (b != null) return b
                }
            } catch (_: Throwable) {
            }
        }
        return null
    }

    private fun bitmapFingerprint(b: Bitmap?): Long {
        if (b == null || b.isRecycled) return 0L
        val w = b.width
        val h = b.height
        if (w <= 0 || h <= 0) return 0L
        var hash = -0x61c8864680b583ebL xor ((w.toLong() shl 32) or (h.toLong() and 0xFFFFFFFFL))
        return try {
            val xs = intArrayOf((w - 1).coerceAtMost(w / 5), w / 2, ((w * 4) / 5).coerceAtLeast(0))
            val ys = intArrayOf((h - 1).coerceAtMost(h / 5), h / 2, ((h * 4) / 5).coerceAtLeast(0))
            for (y in ys) {
                for (x in xs) {
                    hash = (hash * 0x100000001B3L) xor (b.getPixel(x, y).toLong() and 0xFFFFFFFFL)
                }
            }
            if (hash == 0L) 1L else hash
        } catch (_: Throwable) {
            ((w.toLong() shl 32) or (h.toLong() and 0xFFFFFFFFL)) xor System.identityHashCode(b).toLong()
        }
    }

    companion object {
        private const val TAG = "OriginHooks.MusicCoverFlip"

        private const val CLASS_ISLAND_MUSIC_GLIDE_TARGET =
            "com.vivo.musicwidgetmix.view.steep.island.IslandMusicWidget\$h"
        private const val CLASS_ISLAND_MUSIC_WIDGET =
            "com.vivo.musicwidgetmix.view.steep.island.IslandMusicWidget"
        private const val CLASS_REMOTE_MUSIC_MANAGER =
            "com.vivo.island.music.RemoteMusicManager"
        private const val CLASS_MUSIC_CONTROL_PANEL =
            "com.vivo.musicwidgetmix.view.steep.MusicControlPanelView"

        private const val STATE_IDLE = 0
        private const val STATE_EXITING = 1
        private const val STATE_WAITING_AT_90 = 2
        private const val STATE_ENTERING = 3
        private const val TRANSPORT_DEBOUNCE_MS = 280L

        @Volatile private var currentCoverRef: WeakReference<ImageView>? = null
        @Volatile private var currentWidgetRef: WeakReference<View>? = null
        @Volatile private var currentTrackTvRef: WeakReference<View>? = null
        @Volatile private var lastKnownTrackKey: String? = null
        @Volatile private var islandOpenTime: Long = 0L
        @Volatile private var islandExpanded: Boolean = false
        @Volatile private var flipState: Int = STATE_IDLE
        @Volatile private var pendingDirection: Int = 0
        @Volatile private var pendingBitmap: Bitmap? = null
        @Volatile private var pendingDrawable: Drawable? = null
        @Volatile private var pendingResId: Int = 0
        @Volatile private var hasPendingCover: Boolean = false
        @Volatile private var applyingPendingCover: Boolean = false
        @Volatile private var safetyTimeoutRunnable: Runnable? = null
        @Volatile private var currentExitAnimator: ValueAnimator? = null
        @Volatile private var currentEnterAnimator: ValueAnimator? = null
        @Volatile private var fallbackCoverRunnable: Runnable? = null
        @Volatile private var fallbackCoverRef: WeakReference<ImageView>? = null
        @Volatile private var lastTransportMs: Long = 0L
        @Volatile private var lastTransportAction: Int = Int.MIN_VALUE
        @Volatile private var lastIslandPkg: String? = null
    }
}
