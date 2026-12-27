package com.originhooks.app.xposed.handlers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.Log
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.originhooks.app.data.HookPreferences
import com.originhooks.app.model.FeatureRegistry
import com.originhooks.app.xposed.diag.HookDiagnosticTracker
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import java.io.File
import java.util.Locale
import java.util.WeakHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Live CPU/battery temperatures inside the GameCube performance panel
 * (com.vivo.gamecube, OriginOS 5).
 *
 * The stock performance panel shows CPU/GPU frequencies, FPS and battery
 * percent, but no temperatures. This hook injects a flat, stock-styled
 * metrics row directly below the power-mode bar (`mode_shift_bar_layout`):
 * two columns with a large temperature value and a small dim label with a
 * status dot, matching the typography and rhythm of the stock status row.
 * The row is inserted into `performance_content_cl` with a ConstraintLayout
 * top-to-bottom constraint, and the following split line is pushed down by
 * the row height via its top margin, so no existing constraint is rewired.
 * If anything in the injection fails, the stock panel is left untouched.
 */
class GameCubePanelTempsHook(
    private val module: XposedModule,
    private val prefsProvider: () -> SharedPreferences?,
) {
    private val enabledKey = HookPreferences.featureEnabledKey(
        FeatureRegistry.FEATURE_GAMECUBE_PANEL_TEMPS,
    )

    @Volatile
    private var enabled: Boolean = false

    @Volatile
    private var cachedCpuThermalPath: String? = null

    @Volatile
    private var thermalScanned: Boolean = false

    @Volatile
    private var nextThermalScanAtMs: Long = 0L

    @Volatile
    private var cachedGpuThermalPath: String? = null

    @Volatile
    private var gpuThermalScanned: Boolean = false

    @Volatile
    private var nextGpuScanAtMs: Long = 0L

    // Root fallback state for SELinux-blocked /sys/class/thermal reads.
    @Volatile
    private var suUnavailableUntilMs: Long = 0L

    private val rootCacheLock = Any()
    private var rootCachePath: String = ""
    private var rootCacheValue: Int = 0
    private var rootCacheAtMs: Long = 0L

    private class MetricViews(
        val root: LinearLayout,
        val value: TextView,
        val label: TextView,
    )

    private class UpdaterState(
        val runnable: Runnable,
        val cpuMetric: MetricViews,
        val batMetric: MetricViews,
        val gpuMetric: MetricViews?,
        val refreshMetric: MetricViews?,
    )

    private val updaters =
        WeakHashMap<View, UpdaterState>()

    private val watchedPanels =
        java.util.Collections.newSetFromMap(WeakHashMap<View, Boolean>())

    /**
     * OriginOS 7's PerformancePanelPanelView has no onAttachedToWindow
     * override, so the constructor hook is the only injection point. If the
     * panel instance is recycled (detach -> re-attach), restart the updater
     * via an attach-state listener instead.
     */
    private fun watchReattach(panel: View) {
        synchronized(watchedPanels) {
            if (!watchedPanels.add(panel)) return
        }
        panel.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                if (enabled) injectTempsRow(v)
            }

            override fun onViewDetachedFromWindow(v: View) {
                synchronized(updaters) {
                    updaters.remove(v)?.let { v.removeCallbacks(it.runnable) }
                }
            }
        })
    }

    fun install(classLoader: ClassLoader) {
        HookDiagnosticTracker.markInstallStart(FEATURE_ID)
        reloadConfig()
        hookPanelLifecycle(classLoader)
        HookDiagnosticTracker.markInstallFinish(FEATURE_ID)
        module.log(Log.INFO, TAG, "GameCube panel temps installed (enabled=$enabled)")
    }

    fun cleanupForHotReload() {
        enabled = false
        synchronized(updaters) {
            for ((panel, state) in updaters) {
                runCatching { panel.removeCallbacks(state.runnable) }
            }
            updaters.clear()
        }
    }

    fun onRemotePrefsChanged(key: String?) {
        if (key != null && key != enabledKey) return
        reloadConfig()
        module.log(Log.INFO, TAG, "GameCube panel temps enabled=$enabled")
    }

    private fun reloadConfig() {
        enabled = runCatching {
            prefsProvider()?.getBoolean(enabledKey, false) == true
        }.getOrDefault(false)
    }

    private fun hookPanelLifecycle(classLoader: ClassLoader) {
        runCatching {
            val cls = Class.forName(
                "com.vivo.gameassistant.homegui.sideslide.panels.performance.common.panel.PerformancePanelPanelView",
                false,
                classLoader,
            )
            val declared = cls.declaredMethods
            val hasAttachHook = declared.any {
                it.name == "onAttachedToWindow" && it.parameterTypes.isEmpty()
            }
            var hooked = 0
            for (method in declared) {
                if (method.parameterTypes.isNotEmpty()) continue
                if (method.name == "onAttachedToWindow") {
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "PerformancePanelPanelView.onAttachedToWindow",
                    )
                    module.hook(method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            val res = chain.proceed()
                            if (enabled) {
                                (chain.thisObject as? View)?.let { injectTempsRow(it) }
                            }
                            res
                        }
                    hooked++
                } else if (method.name == "onDetachedFromWindow") {
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "PerformancePanelPanelView.onDetachedFromWindow",
                    )
                    module.hook(method)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            (chain.thisObject as? View)?.let { panel ->
                                synchronized(updaters) {
                                    updaters.remove(panel)?.let { panel.removeCallbacks(it.runnable) }
                                }
                            }
                            chain.proceed()
                        }
                    hooked++
                }
            }
            // OriginOS 7 (GameCube 15.x) has no onAttachedToWindow override:
            // the layout is inflated in the constructor, so inject right after
            // the innermost constructor returns.
            if (!hasAttachHook) {
                val ctors = cls.declaredConstructors.filter { it.parameterTypes.isNotEmpty() }
                val maxParams = ctors.maxOfOrNull { it.parameterCount } ?: 0
                for (ctor in ctors) {
                    if (ctor.parameterCount != maxParams) continue
                    ctor.isAccessible = true
                    val hitCounter = HookDiagnosticTracker.recordHookInstalled(
                        FEATURE_ID, "PerformancePanelPanelView.<ctor>",
                    )
                    module.hook(ctor)
                        .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE)
                        .intercept { chain ->
                            hitCounter?.incrementAndGet()
                            val res = chain.proceed()
                            if (enabled) {
                                (chain.thisObject as? View)?.let { panel ->
                                    injectTempsRow(panel)
                                    watchReattach(panel)
                                }
                            }
                            res
                        }
                    hooked++
                }
            }
            module.log(Log.INFO, TAG, "Hooked performance panel lifecycle ($hooked methods, attachHook=$hasAttachHook)")
            HookDiagnosticTracker.recordInfo(
                FEATURE_ID, TAG,
                "Hooked performance panel lifecycle ($hooked methods, attachHook=$hasAttachHook)",
            )
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "Performance panel hook skipped: ${err.message}")
            HookDiagnosticTracker.recordWarning(
                FEATURE_ID, TAG, "Performance panel hook skipped: ${err.message}", err,
            )
        }
    }

    private fun injectTempsRow(panel: View) {
        runCatching {
            val existing = synchronized(updaters) { updaters.containsKey(panel) }
            if (existing) return
            val ctx = panel.context ?: return
            val pkg = ctx.packageName
            val res = panel.resources
            fun idOf(name: String): Int = res.getIdentifier(name, "id", pkg)

            val content = panel.findViewById<ViewGroup>(idOf("performance_content_cl")) ?: return
            val anchorId = idOf("mode_shift_bar_layout")
            if (anchorId == 0) return
            if (content.findViewWithTag<View>(ROW_TAG) != null) {
                startUpdater(panel, null, null, null, null)
                return
            }

            val density = ctx.resources.displayMetrics.density
            fun dp(value: Float): Int = (value * density).toInt().coerceAtLeast(1)
            fun dpf(value: Float): Float = value * density
            val medium = runCatching {
                Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }.getOrDefault(Typeface.DEFAULT_BOLD)

            fun createMetric(
                rootTag: String,
                valueTag: String,
                labelTag: String,
                gravity: Int,
            ): MetricViews {
                val value = TextView(ctx).apply {
                    tag = valueTag
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, dpf(13.5f))
                    setTextColor(Color.WHITE)
                    typeface = medium
                    includeFontPadding = false
                    this.gravity = gravity
                    maxLines = 1
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                }
                val label = TextView(ctx).apply {
                    tag = labelTag
                    setTextSize(TypedValue.COMPLEX_UNIT_PX, dpf(8f))
                    setTextColor(COLOR_LABEL)
                    includeFontPadding = false
                    this.gravity = gravity
                    maxLines = 1
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply {
                        topMargin = dp(2f)
                    }
                }
                val root = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    tag = rootTag
                    this.gravity = gravity
                    addView(value)
                    addView(label)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f,
                    )
                }
                return MetricViews(root, value, label)
            }

            val cpuMetric = createMetric(CPU_CHIP_TAG, CPU_TAG, CPU_DOT_TAG, Gravity.START)
            val hasGpuZone = findGpuThermalZonePath() != null
            val gpuMetric = if (hasGpuZone) {
                createMetric(GPU_CHIP_TAG, GPU_TAG, GPU_DOT_TAG, Gravity.CENTER_HORIZONTAL)
            } else {
                null
            }
            // OriginOS 7 GameCube 15.x dropped the stock refresh-rate line
            // (tv_refresh_rate); show our own chip when it is absent.
            val showRefresh = idOf("tv_refresh_rate") == 0
            val refreshMetric = if (showRefresh) {
                createMetric(REFRESH_CHIP_TAG, REFRESH_TAG, REFRESH_DOT_TAG, Gravity.CENTER_HORIZONTAL)
            } else {
                null
            }
            val batMetric = createMetric(BAT_CHIP_TAG, BAT_TAG, BAT_DOT_TAG, Gravity.END)

            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                tag = ROW_TAG
                setPadding(dp(15f), dp(4f), dp(15f), dp(3f))
                minimumHeight = dp(ROW_HEIGHT_DP)
                addView(cpuMetric.root)
                if (gpuMetric != null) addView(gpuMetric.root)
                if (refreshMetric != null) addView(refreshMetric.root)
                addView(batMetric.root)
            }

            // GameCube ships an obfuscated ConstraintLayout whose LayoutParams
            // class/field names differ from stock androidx. Clone an existing
            // sibling's LayoutParams and copy every int field (obfuscated
            // anchor ids, etc.) so the new row inherits valid constraints.
            fun cloneParams(srcLp: ViewGroup.LayoutParams): ViewGroup.LayoutParams? {
                val lpClass = srcLp.javaClass
                val whCtor = lpClass.constructors.firstOrNull { ctor ->
                    ctor.parameterCount == 2 &&
                        ctor.parameterTypes[0] == Integer.TYPE &&
                        ctor.parameterTypes[1] == Integer.TYPE
                } ?: return null
                val lp = whCtor.newInstance(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ) as ViewGroup.LayoutParams
                var fieldCls: Class<*>? = lpClass
                while (fieldCls != null && fieldCls != ViewGroup.MarginLayoutParams::class.java) {
                    for (field in fieldCls.declaredFields) {
                        if (field.type != Integer.TYPE) continue
                        runCatching {
                            field.isAccessible = true
                            field.setInt(lp, field.getInt(srcLp))
                        }
                    }
                    fieldCls = fieldCls.superclass
                }
                return lp
            }

            val split = content.findViewById<View>(idOf("split_line_layout_refreshrate"))
            if (split != null) {
                // OriginOS 5: split line's params already carry
                // topToBottom = mode_shift_bar_layout and start-to-parent.
                val srcLp = split.layoutParams ?: return
                val lp = cloneParams(srcLp) ?: return
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                (lp as? ViewGroup.MarginLayoutParams)?.let { margin ->
                    margin.topMargin = dp(2f)
                    margin.leftMargin = 0
                    margin.rightMargin = 0
                }
                row.layoutParams = lp
                content.addView(row)

                // Push everything below the anchor down by the row height.
                (split.layoutParams as? ViewGroup.MarginLayoutParams)?.let { params ->
                    params.topMargin += dp(ROW_HEIGHT_DP)
                }
            } else {
                // OriginOS 7 (GameCube 15.x): no split line / tv_refresh_rate.
                // Anchor the row below the mode bar and re-target the group
                // container's top constraint to sit below our row.
                val group = content.findViewById<View>(idOf("group_container_view")) ?: return
                val groupLp = group.layoutParams ?: return
                val lp = cloneParams(groupLp) ?: return
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                lp.height = ViewGroup.LayoutParams.WRAP_CONTENT
                (lp as? ViewGroup.MarginLayoutParams)?.let { margin ->
                    margin.topMargin = dp(2f)
                    margin.leftMargin = 0
                    margin.rightMargin = 0
                }
                row.id = View.generateViewId()
                row.layoutParams = lp
                content.addView(row)
                retargetTopAnchor(groupLp, anchorId, row.id)
                content.requestLayout()
            }

            module.log(Log.INFO, TAG, "Injected temperature row into performance panel")
            HookDiagnosticTracker.recordInfo(
                FEATURE_ID, TAG,
                "Injected temperature row into performance panel (gpu=$hasGpuZone)",
            )
            startUpdater(panel, cpuMetric, batMetric, gpuMetric, refreshMetric)
        }.onFailure { err ->
            module.log(Log.WARN, TAG, "Temperature row injection skipped: ${err.message}")
            HookDiagnosticTracker.recordWarning(
                FEATURE_ID, TAG, "Temperature row injection skipped: ${err.message}", err,
            )
        }
    }

    private fun retargetTopAnchor(lp: ViewGroup.LayoutParams, fromId: Int, toId: Int) {
        if (fromId == 0 || toId == 0 || fromId == toId) return
        var fieldCls: Class<*>? = lp.javaClass
        while (fieldCls != null && fieldCls != ViewGroup.MarginLayoutParams::class.java) {
            for (field in fieldCls.declaredFields) {
                if (field.type != Integer.TYPE) continue
                runCatching {
                    field.isAccessible = true
                    if (field.getInt(lp) == fromId) field.setInt(lp, toId)
                }
            }
            fieldCls = fieldCls.superclass
        }
    }

    private fun findMetric(
        panel: View,
        rootTag: String,
        valueTag: String,
        labelTag: String,
    ): MetricViews? {
        val root = panel.findViewWithTag<LinearLayout>(rootTag) ?: return null
        val value = panel.findViewWithTag<TextView>(valueTag) ?: return null
        val label = panel.findViewWithTag<TextView>(labelTag) ?: return null
        return MetricViews(root, value, label)
    }

    private fun startUpdater(
        panel: View,
        cpuMetric: MetricViews?,
        batMetric: MetricViews?,
        gpuMetric: MetricViews?,
        refreshMetric: MetricViews?,
    ) {
        synchronized(updaters) {
            if (updaters.containsKey(panel)) return
            val cpu = cpuMetric ?: findMetric(panel, CPU_CHIP_TAG, CPU_TAG, CPU_DOT_TAG) ?: return
            val bat = batMetric ?: findMetric(panel, BAT_CHIP_TAG, BAT_TAG, BAT_DOT_TAG) ?: return
            val gpu = gpuMetric ?: findMetric(panel, GPU_CHIP_TAG, GPU_TAG, GPU_DOT_TAG)
            val refresh = refreshMetric ?: findMetric(panel, REFRESH_CHIP_TAG, REFRESH_TAG, REFRESH_DOT_TAG)
            lateinit var runnable: Runnable
            runnable = Runnable {
                if (!panel.isAttachedToWindow) {
                    synchronized(updaters) { updaters.remove(panel) }
                    return@Runnable
                }
                updateTexts(panel.context, cpu, bat, gpu, refresh)
                panel.postDelayed(runnable, UPDATE_INTERVAL_MS)
            }
            updaters[panel] = UpdaterState(runnable, cpu, bat, gpu, refresh)
            panel.post(runnable)
        }
    }

    private fun updateTexts(
        ctx: Context,
        cpuMetric: MetricViews,
        batMetric: MetricViews,
        gpuMetric: MetricViews?,
        refreshMetric: MetricViews?,
    ) {
        runCatching {
            val cpuC = readCpuThermalTempC()
            val batC = readBatteryTempC(ctx)
            val batLabel = batteryLabel()
            applyMetric(cpuMetric, "CPU", cpuC, isCpu = true)
            applyMetric(batMetric, batLabel, batC, isCpu = false)
            if (gpuMetric != null) {
                val gpuC = readGpuThermalTempC()
                applyMetric(gpuMetric, "GPU", gpuC, isCpu = true)
            }
            if (refreshMetric != null) {
                applyRefreshMetric(refreshMetric, refreshLabel(), readRefreshRateHz(ctx))
            }
        }
    }

    private fun refreshLabel(): String = when (Locale.getDefault().language) {
        "ru" -> "Частота"
        "zh" -> "刷新率"
        "vi" -> "Tần số"
        "es" -> "Tasa"
        "pt" -> "Taxa"
        "id" -> "Refresh"
        "ja" -> "リフレッシュ"
        "ko" -> "주사율"
        "th" -> "รีเฟรช"
        "uk" -> "Частота"
        else -> "Refresh"
    }

    private fun readRefreshRateHz(ctx: Context): Float {
        return runCatching {
            val dm = ctx.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: ctx.display
            display?.refreshRate?.takeIf { it in 1f..360f } ?: 0f
        }.getOrDefault(0f)
    }

    private fun applyRefreshMetric(metric: MetricViews, label: String, hz: Float) {
        val accent = if (hz > 0f) COLOR_COLD else COLOR_UNKNOWN
        val valueText = SpannableStringBuilder()
        if (hz > 0f) {
            valueText.append(hz.roundToInt().toString())
            val unitStart = valueText.length
            valueText.append("Hz")
            valueText.setSpan(
                RelativeSizeSpan(0.64f),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            valueText.setSpan(
                ForegroundColorSpan(COLOR_UNIT),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        } else {
            valueText.append("--")
            val unitStart = valueText.length
            valueText.append("Hz")
            valueText.setSpan(
                RelativeSizeSpan(0.64f),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            valueText.setSpan(
                ForegroundColorSpan(COLOR_DIM),
                0,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        metric.value.text = valueText

        val labelText = SpannableStringBuilder()
        labelText.append("●")
        labelText.setSpan(
            ForegroundColorSpan(accent),
            0,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        labelText.setSpan(
            RelativeSizeSpan(0.72f),
            0,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        labelText.append("  ")
        val textStart = labelText.length
        labelText.append(label)
        labelText.setSpan(
            ForegroundColorSpan(COLOR_LABEL),
            textStart,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        metric.label.text = labelText
    }

    private fun batteryLabel(): String = when (Locale.getDefault().language) {
        "ru" -> "Батарея"
        "zh" -> "电池"
        "vi" -> "Pin"
        "es" -> "Batería"
        "pt" -> "Bateria"
        "id" -> "Baterai"
        "ja" -> "バッテリー"
        "ko" -> "배터리"
        "th" -> "แบตเตอรี่"
        "uk" -> "Батарея"
        else -> "Battery"
    }

    private fun applyMetric(metric: MetricViews, label: String, tempC: Float, isCpu: Boolean) {
        val accent = tempColor(tempC, isCpu)
        val hot = isHot(tempC, isCpu)
        val valueText = SpannableStringBuilder()
        if (tempC > 0f) {
            val num = String.format(Locale.getDefault(), "%.1f", tempC)
            valueText.append(num)
            if (hot) {
                valueText.setSpan(
                    ForegroundColorSpan(COLOR_HOT_TEXT),
                    0,
                    valueText.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
            val unitStart = valueText.length
            valueText.append("°C")
            valueText.setSpan(
                RelativeSizeSpan(0.64f),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            valueText.setSpan(
                ForegroundColorSpan(COLOR_UNIT),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        } else {
            valueText.append("--")
            val unitStart = valueText.length
            valueText.append("°C")
            valueText.setSpan(
                RelativeSizeSpan(0.64f),
                unitStart,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
            valueText.setSpan(
                ForegroundColorSpan(COLOR_DIM),
                0,
                valueText.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        metric.value.text = valueText

        val labelText = SpannableStringBuilder()
        labelText.append("●")
        labelText.setSpan(
            ForegroundColorSpan(accent),
            0,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        labelText.setSpan(
            RelativeSizeSpan(0.72f),
            0,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        labelText.append("  ")
        val textStart = labelText.length
        labelText.append(label)
        labelText.setSpan(
            ForegroundColorSpan(COLOR_LABEL),
            textStart,
            labelText.length,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        metric.label.text = labelText
    }

    private fun tempColor(tempC: Float, isCpu: Boolean): Int {
        if (tempC <= 0f) return COLOR_UNKNOWN
        return if (isCpu) {
            when {
                tempC < 55f -> COLOR_COLD
                tempC < 72f -> COLOR_MID
                else -> COLOR_HOT
            }
        } else {
            when {
                tempC < 34f -> COLOR_COLD
                tempC < 42f -> COLOR_MID
                else -> COLOR_HOT
            }
        }
    }

    private fun isHot(tempC: Float, isCpu: Boolean): Boolean {
        if (tempC <= 0f) return false
        return if (isCpu) tempC >= 78f else tempC >= 45f
    }

    private fun readBatteryTempC(ctx: Context): Float {
        val intent = ctx.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        ) ?: return 0f
        val raw = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        return if (raw > 0) raw / 10f else 0f
    }

    private fun readCpuThermalTempC(): Float {
        val now = SystemClock.elapsedRealtime()
        if (!thermalScanned || (cachedCpuThermalPath == null && now >= nextThermalScanAtMs)) {
            thermalScanned = true
            nextThermalScanAtMs = now + THERMAL_RETRY_MS
            cachedCpuThermalPath = findCpuThermalZonePath()
        }
        val path = cachedCpuThermalPath ?: return 0f
        return rawToCelsius(readTempRaw(path))
    }

    private fun readGpuThermalTempC(): Float {
        val path = findGpuThermalZonePath() ?: return 0f
        return rawToCelsius(readTempRaw(path))
    }

    private fun rawToCelsius(raw: Int): Float {
        if (raw <= 0) return 0f
        val c = when {
            raw > 1000 -> raw / 1000f
            raw > 200 -> raw / 10f
            else -> raw.toFloat()
        }
        return if (c in 10f..110f) c else 0f
    }

    private fun findCpuThermalZonePath(): String? =
        findThermalZonePath { type ->
            if (type.startsWith("cpu-0") || type.contains("cpuss") || type.contains("mtktscpu")) 2
            else if (type.contains("cpu") || type.contains("soc") || type.contains("tsens") || type.contains("skin")) 1
            else 0
        }

    private fun findGpuThermalZonePath(): String? {
        val now = SystemClock.elapsedRealtime()
        if (!gpuThermalScanned || (cachedGpuThermalPath == null && now >= nextGpuScanAtMs)) {
            gpuThermalScanned = true
            nextGpuScanAtMs = now + THERMAL_RETRY_MS
            cachedGpuThermalPath = findThermalZonePath { type ->
                if (type.contains("gpu") || type.startsWith("gpuss")) 2 else 0
            }
        }
        return cachedGpuThermalPath
    }

    /**
     * Picks the best matching readable thermal zone; [score] returns 2 for an
     * exact target, 1 for an acceptable fallback and 0 to skip. Prefers
     * higher score, keeping the first zone on ties.
     */
    private fun findThermalZonePath(score: (String) -> Int): String? {
        val dir = File("/sys/class/thermal")
        val zones = dir.listFiles { f -> f.name.startsWith("thermal_zone") } ?: return null
        var bestPath: String? = null
        var bestScore = 0
        for (z in zones.sortedBy { it.name }) {
            val type = readTextMaybeRoot(File(z, "type").absolutePath)?.lowercase(Locale.US) ?: continue
            val s = score(type)
            if (s <= bestScore) continue
            val tempPath = File(z, "temp").absolutePath
            if (readTempRaw(tempPath) <= 0) continue
            bestScore = s
            bestPath = tempPath
            if (s >= 2) break
        }
        return bestPath
    }

    private fun readTempRaw(path: String): Int {
        val direct = readFirstLineInt(path)
        if (direct > 0) return direct
        return readIntViaSu(path)
    }

    private fun readTextMaybeRoot(path: String): String? =
        readFirstLine(path) ?: readLineViaSu(path)

    /**
     * Root fallback for OriginOS 7 builds where SELinux may block the GameCube
     * process from reading /sys/class/thermal. Throttled with a short cache
     * and a failure backoff so a missing/denied su never costs every tick.
     */
    private fun readIntViaSu(path: String): Int {
        val now = SystemClock.elapsedRealtime()
        if (now < suUnavailableUntilMs) return 0
        synchronized(rootCacheLock) {
            if (rootCachePath == path && now - rootCacheAtMs < SU_CACHE_MS) {
                return rootCacheValue
            }
        }
        val text = readLineViaSuWithState(path, now)
        val value = text?.toIntOrNull()?.takeIf { it > 0 } ?: 0
        if (value > 0) {
            synchronized(rootCacheLock) {
                rootCachePath = path
                rootCacheValue = value
                rootCacheAtMs = now
            }
        }
        return value
    }

    private fun readLineViaSu(path: String): String? {
        val now = SystemClock.elapsedRealtime()
        if (now < suUnavailableUntilMs) return null
        return readLineViaSuWithState(path, now)
    }

    private fun readLineViaSuWithState(path: String, now: Long): String? = runCatching {
        val proc = ProcessBuilder("su", "-c", "cat '$path'")
            .redirectErrorStream(true)
            .start()
        val line = proc.inputStream.bufferedReader().use { it.readLine()?.trim() }
        if (!proc.waitFor(1500, TimeUnit.MILLISECONDS)) {
            runCatching { proc.destroy() }
            suUnavailableUntilMs = now + SU_FAIL_BACKOFF_MS
            return@runCatching null
        }
        if (proc.exitValue() != 0) {
            // Missing su binary / shell error: back off so we do not spawn
            // a failing process on every tick. A readable-but-empty node
            // simply returns null without disabling root for other nodes.
            if (line.isNullOrEmpty() || line.contains("not found", ignoreCase = true)) {
                suUnavailableUntilMs = now + SU_FAIL_BACKOFF_MS
            }
            return@runCatching null
        }
        line?.takeIf { it.isNotEmpty() }
    }.onFailure {
        suUnavailableUntilMs = now + SU_FAIL_BACKOFF_MS
    }.getOrNull()

    private fun readFirstLine(path: String): String? = runCatching {
        File(path).bufferedReader().use { it.readLine()?.trim() }
    }.getOrNull()

    private fun readFirstLineInt(path: String): Int =
        readFirstLine(path)?.toIntOrNull() ?: 0

    companion object {
        private const val TAG = "OriginHooks/PanelTemps"
        private val FEATURE_ID = FeatureRegistry.FEATURE_GAMECUBE_PANEL_TEMPS
        private const val ROW_TAG = "oh_panel_temps_row"
        private const val CPU_TAG = "oh_panel_temps_cpu"
        private const val BAT_TAG = "oh_panel_temps_bat"
        private const val GPU_TAG = "oh_panel_temps_gpu"
        private const val CPU_CHIP_TAG = "oh_panel_temps_cpu_chip"
        private const val BAT_CHIP_TAG = "oh_panel_temps_bat_chip"
        private const val GPU_CHIP_TAG = "oh_panel_temps_gpu_chip"
        private const val CPU_DOT_TAG = "oh_panel_temps_cpu_dot"
        private const val BAT_DOT_TAG = "oh_panel_temps_bat_dot"
        private const val GPU_DOT_TAG = "oh_panel_temps_gpu_dot"
        private const val REFRESH_TAG = "oh_panel_temps_hz"
        private const val REFRESH_CHIP_TAG = "oh_panel_temps_hz_chip"
        private const val REFRESH_DOT_TAG = "oh_panel_temps_hz_dot"
        private const val UPDATE_INTERVAL_MS = 1000L
        private const val THERMAL_RETRY_MS = 5000L
        private const val SU_CACHE_MS = 1500L
        private const val SU_FAIL_BACKOFF_MS = 60_000L
        private const val ROW_HEIGHT_DP = 38f

        private val COLOR_COLD: Int = Color.parseColor("#7CC8FF")
        private val COLOR_MID: Int = Color.parseColor("#FFCF44")
        private val COLOR_HOT: Int = Color.parseColor("#FF6B6B")
        private val COLOR_UNKNOWN: Int = Color.argb(102, 255, 255, 255)
        private val COLOR_LABEL: Int = Color.argb(153, 255, 255, 255)
        private val COLOR_UNIT: Int = Color.argb(204, 255, 255, 255)
        private val COLOR_DIM: Int = Color.argb(153, 255, 255, 255)
        private val COLOR_HOT_TEXT: Int = Color.parseColor("#FFFF9E92")
    }
}
