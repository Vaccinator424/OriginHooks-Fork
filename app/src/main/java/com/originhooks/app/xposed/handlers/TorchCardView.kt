package com.originhooks.app.xposed.handlers

import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import java.util.Arrays
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Expanded Origin Island torch card, ported from ZeroXWare TorchCard.kt.
 *
 * Custom drawn glow/arc/glyph with:
 * - tap on the torch glyph to toggle the flashlight,
 * - vertical drag to change brightness/reach,
 * - horizontal drag to change beam angle,
 * - torch state watcher and settings persistence (zeroxware_torch_*).
 */
class TorchCardView(context: Context) : View(context) {
    private val density: Float = resources.displayMetrics.density
    private val torch = FlashlightTorch(context)
    private val maximum: Int = torch.levels
    private val stepless: Boolean = torch.stepless
    private var level: Int = runCatching {
        Settings.Global.getInt(context.contentResolver, torch.levelSetting, maximum)
    }.getOrDefault(maximum).coerceIn(1, maximum)

    private var torchOn: Boolean = runCatching {
        Settings.Global.getInt(context.contentResolver, SETTING_ON, 0) == 1
    }.getOrDefault(false)

    private var reach: Float = share(level)
    private var beam: Float = runCatching {
        Settings.Global.getInt(context.contentResolver, SETTING_BEAM, DEFAULT_BEAM)
    }.getOrDefault(DEFAULT_BEAM).toFloat().coerceIn(MIN_BEAM, MAX_BEAM)
    private var shown: Float = 0f
    private var glow: Bitmap? = null
    private var glowDirty: Boolean = true
    private var glowField: GlowField? = null
    private var settle: ValueAnimator? = null
    private var appear: ValueAnimator? = null
    private var gesture: Gesture? = null
    private var sent: Int = 0
    private var sentAt: Long = 0L
    private var watching: Boolean = false

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = density * 1.7f
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val glyph = Path()
    private val glyphBounds = RectF()
    private val slop = ViewConfiguration.get(context).scaledTouchSlop

    private val catchUp = Runnable {
        if (torchOn && gesture != null && sent != level) {
            send(level)
        }
    }

    private val watcher = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != torch.id) return
            torchOn = enabled
            if (enabled) {
                level = torch.level(level).coerceIn(1, maximum)
                if (gesture == null) {
                    reach = share(level)
                }
            }
            refresh()
        }
    }

    init {
        isClickable = true
        isFocusable = true
        describe()
    }

    private fun refresh() {
        glowDirty = true
        describe()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!watching) {
            val ok = runCatching {
                torch.listen(watcher, Handler(Looper.getMainLooper()))
            }.isSuccess
            watching = ok
        }
        appear?.cancel()
        appear = tween(shown, 1.0f, APPEAR_MS, DecelerateInterpolator(1.6f)) { value ->
            shown = value
        }
    }

    override fun onDetachedFromWindow() {
        if (watching) {
            runCatching { torch.stopListening(watcher) }
        }
        watching = false
        appear?.cancel()
        settle?.cancel()
        removeCallbacks(catchUp)
        super.onDetachedFromWindow()
    }

    private fun tween(
        from: Float,
        to: Float,
        ms: Long,
        ease: TimeInterpolator,
        set: (Float) -> Unit,
    ): ValueAnimator {
        val animator = ValueAnimator.ofFloat(from, to)
        animator.duration = ms
        animator.interpolator = ease
        animator.addUpdateListener {
            set((it.animatedValue as Float))
            glowDirty = true
            invalidate()
        }
        animator.start()
        return animator
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = resolveSize((density * CARD_WIDTH_DP).roundToInt(), widthMeasureSpec)
        setMeasuredDimension(
            width,
            resolveSize((width * CARD_RATIO).roundToInt(), heightMeasureSpec),
        )
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        glow = null
        glowDirty = true
    }

    private val originX: Float get() = width / 2.0f
    private val originY: Float get() = height * ORIGIN_Y
    private val fullReach: Float get() = width * FULL_REACH
    private val radius: Float
        get() = (width * 0.1f) + ((fullReach - (width * 0.1f)) * reach)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        if ((if (torchOn) shown else 0f) > 0f) {
            if (glowDirty || glow == null) renderGlow()
            val bitmap = glow
            if (bitmap != null) {
                canvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(0f, 0f, width.toFloat(), bitmap.height / GLOW_SCALE),
                    glowPaint,
                )
            }
        }
        val f = if (torchOn) shown else OFF_ARCS
        drawDots(canvas, f)
        val r = radius
        arcPaint.color = ARC
        arcPaint.alpha = (255 * f).roundToInt()
        val rect = RectF(originX - r, originY - r, originX + r, originY + r)
        canvas.drawArc(rect, -90f - beam, 2 * beam, false, arcPaint)
        if (torchOn) {
            drawSun(canvas, r, shown)
        }
        drawTorch(canvas)
    }

    private fun drawDots(canvas: Canvas, alpha: Float) {
        val reachPx = fullReach
        val count = kotlin.math.max(
            Math.toRadians((beam * 2).toDouble()).let { it * reachPx / (density * DOT_SPACING_DP) }
                .toFloat().roundToInt(),
            2,
        )
        dotPaint.color = DOTS
        dotPaint.alpha = (179 * alpha).roundToInt()
        for (i in 0..count) {
            val rad = Math.toRadians((-beam + (2 * beam * i) / count).toDouble())
            canvas.drawCircle(
                originX + sin(rad).toFloat() * reachPx,
                originY - cos(rad).toFloat() * reachPx,
                density * DOT_RADIUS_DP,
                dotPaint,
            )
        }
    }

    private fun drawSun(canvas: Canvas, r: Float, alpha: Float) {
        val rad = Math.toRadians((beam + SUN_ANGLE).toDouble())
        val dist = r + density * SUN_OFFSET_DP
        val sx = originX + sin(rad).toFloat() * dist
        val sy = originY - dist * cos(rad).toFloat()
        arcPaint.color = ARC
        val a = 255 * alpha
        arcPaint.alpha = a.roundToInt()
        val stroke = arcPaint.strokeWidth
        arcPaint.strokeWidth = density * 1.2f
        canvas.drawCircle(sx, sy, density * 2.7f, arcPaint)
        arcPaint.strokeWidth = stroke
        dotPaint.color = ARC
        dotPaint.alpha = a.roundToInt()
        for (i in 0 until 8) {
            val rad2 = Math.toRadians(i * 45.0)
            canvas.drawCircle(
                density * 5.0f * cos(rad2).toFloat() + sx,
                density * 5.0f * sin(rad2).toFloat() + sy,
                density * 0.75f,
                dotPaint,
            )
        }
    }

    private fun drawTorch(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val head = TORCH_HEAD * w
        val handle = TORCH_HANDLE * w
        val top = TORCH_TOP * h
        val bottom = h * TORCH_BOTTOM
        val neck = (bottom - top) * TORCH_NECK + top
        val shoulder = (neck - top) * 0.38f + top
        val cx = w / 2.0f
        val inset = 0.14f * head
        glyph.reset()
        val halfHead = head / 2.0f
        val headLeft = cx - halfHead
        val headLeftIn = headLeft + inset
        glyph.moveTo(headLeftIn, top)
        val headRight = halfHead + cx
        glyph.lineTo(headRight - inset, top)
        val topIn = inset + top
        glyph.quadTo(headRight, top, headRight, topIn)
        glyph.lineTo(headRight, shoulder)
        val halfHandle = handle / 2.0f
        val handleRight = cx + halfHandle
        glyph.lineTo(handleRight, neck)
        val handleInset = 0.36f * handle
        val handleBottom = bottom - handleInset
        glyph.lineTo(handleRight, handleBottom)
        glyph.quadTo(handleRight, bottom, handleRight - handleInset, bottom)
        val handleLeft = cx - halfHandle
        glyph.lineTo(handleInset + handleLeft, bottom)
        glyph.quadTo(handleLeft, bottom, handleLeft, handleBottom)
        glyph.lineTo(handleLeft, neck)
        glyph.lineTo(headLeft, shoulder)
        glyph.lineTo(headLeft, topIn)
        glyph.quadTo(headLeft, top, headLeftIn, top)
        glyph.close()
        val neckToBottom = bottom - neck
        val btnTop = neck + 0.2f * neckToBottom
        val btnHalf = (handle * OFF_ARCS) / 2.0f
        glyph.addRoundRect(
            RectF(cx - btnHalf, btnTop, cx + btnHalf, neckToBottom * 0.22f + btnTop),
            btnHalf,
            btnHalf,
            Path.Direction.CCW,
        )
        glyph.fillType = Path.FillType.EVEN_ODD
        glyph.computeBounds(glyphBounds, true)
        glyphPaint.color = if (torchOn) TORCH_ON else TORCH_OFF
        canvas.drawPath(glyph, glyphPaint)
    }

    private fun renderGlow() {
        glowDirty = false
        val w = (width * GLOW_SCALE).roundToInt().coerceAtLeast(1)
        val h = (height * GLOW_SCALE).roundToInt().coerceAtLeast(1)
        var bitmap = glow
        if (bitmap == null || bitmap.width != w || bitmap.height != h) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            glow = bitmap
        }
        val ox = originX * GLOW_SCALE
        val oy = originY * GLOW_SCALE
        val cardW = width * GLOW_SCALE
        val field = glowField?.takeIf { it.fits(w, h, ox, oy) }
            ?: GlowField(w, h, ox, oy, cardW).also { glowField = it }
        val pixels = field.pixels
        Arrays.fill(pixels, 0)
        val r = radius * GLOW_SCALE
        val reachPx = fullReach * GLOW_SCALE
        val strength = shown * ((reach * 0.38f) + 0.62f)
        for (i in pixels.indices) {
            val dist = field.distance[i]
            val angle = field.angle[i]
            val cone = smooth(beam + BEAM_SOFTNESS, beam - BEAM_SOFTNESS, angle)
            val beamPart = if (cone <= 0f) {
                0f
            } else {
                cone * (
                    (exp(-dist / (OFF_ARCS * r)) * 0.95f) +
                        ((1f - smooth(0.45f * r, r * 1.2f, dist)) * 0.6f) +
                        ((1f - smooth(r, reachPx * 1.1f, dist)) * 0.16f)
                    )
            }
            val direct = (beamPart + field.core[i]) * strength
            val total = (field.haze[i] * strength) + direct
            val alpha = total.coerceIn(0f, 1f)
            if (alpha > 0.002f) {
                val soft = smooth(0f, 1.1f, dist / r)
                val directShare = direct / total
                val hazeShare = 1 - directShare
                val red = (lerp(255f, 172f, soft) * directShare + 86f * hazeShare).roundToInt()
                val green = (lerp(255f, 178f, soft) * directShare + 92f * hazeShare).roundToInt()
                val blue = (directShare * 255f + hazeShare * 160f).roundToInt()
                val a = (255f * alpha).roundToInt()
                pixels[i] = (red shl 8) or (a shl 24) or (green shl 16) or blue
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                settle?.cancel()
                gesture = Gesture(event.x, event.y, reach, beam)
            }
            MotionEvent.ACTION_UP -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                val g = gesture
                gesture = null
                if (g != null && g.moved) {
                    runCatching {
                        Settings.Global.putInt(
                            context.contentResolver,
                            SETTING_BEAM,
                            beam.roundToInt(),
                        )
                    }
                    if (stepless && torchOn) {
                        if (sent != level) send(level)
                        keep(true, level)
                    }
                    settle = tween(reach, share(level), SETTLE_MS, DecelerateInterpolator()) {
                        reach = it
                    }
                } else if (onTorch(event.x, event.y)) {
                    switchTo(!torchOn, level)
                    performHapticFeedback(6)
                }
                performClick()
            }
            MotionEvent.ACTION_MOVE -> {
                val g = gesture
                if (g != null) {
                    if (!g.moved) {
                        g.moved = hypot(event.x - g.x, event.y - g.y) > slop
                    }
                    if (g.moved) drag(g, event.x, event.y)
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                gesture = null
            }
            else -> return super.onTouchEvent(event)
        }
        return true
    }

    private fun drag(g: Gesture, x: Float, y: Float) {
        beam = (g.beam + (((x - g.x) / width) * BEAM_PER_WIDTH)).coerceIn(MIN_BEAM, MAX_BEAM)
        val newReach = (g.reach + ((g.y - y) / (height * REACH_PER_HEIGHT))).coerceIn(0f, 1f)
        reach = newReach
        val wanted = levelAt(newReach)
        if (wanted != level || !torchOn) {
            val wasOn = torchOn
            if (!stepless || !wasOn) {
                switchTo(true, wanted)
            } else {
                level = wanted
                removeCallbacks(catchUp)
                val delay = (sentAt + SEND_MS) - SystemClock.uptimeMillis()
                if (delay <= 0) send(wanted) else postDelayed(catchUp, delay)
                describe()
            }
            if (!stepless || !wasOn || wanted == 1 || wanted == maximum) {
                performHapticFeedback(4)
            }
        }
        glowDirty = true
        invalidate()
    }

    private fun send(wanted: Int) {
        sent = wanted
        sentAt = SystemClock.uptimeMillis()
        runCatching { torch.set(true, wanted) }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun onTorch(x: Float, y: Float): Boolean {
        val margin = density * 14f
        return !(x > glyphBounds.right + margin || glyphBounds.left - margin > x) &&
            y <= glyphBounds.bottom + margin && glyphBounds.top - margin <= y
    }

    private fun share(value: Int): Float {
        return if (maximum > 1) (value - 1.0f) / (maximum - 1) else 1.0f
    }

    private fun levelAt(share: Float): Int {
        return (1 + (share * (maximum - 1))).roundToInt().coerceIn(1, maximum)
    }

    private fun describe() {
        contentDescription = if (torchOn) {
            if (stepless) "Фонарик, яркость $level %" else "Фонарик, яркость $level из $maximum"
        } else null
    }

    private fun switchTo(on: Boolean, wanted: Int) {
        torchOn = on
        level = wanted
        runCatching {
            torch.set(on, wanted)
            sent = if (on) wanted else 0
            sentAt = SystemClock.uptimeMillis()
            keep(on, wanted)
        }
        refresh()
    }

    private fun keep(on: Boolean, wanted: Int) {
        runCatching {
            Settings.Global.putInt(context.contentResolver, SETTING_ON, if (on) 1 else 0)
            Settings.Global.putInt(context.contentResolver, torch.levelSetting, wanted)
        }
    }

    private class Gesture(
        val x: Float,
        val y: Float,
        val reach: Float,
        val beam: Float,
    ) {
        var moved: Boolean = false
    }

    private class GlowField(
        val w: Int,
        val h: Int,
        val ox: Float,
        val oy: Float,
        cardW: Float,
    ) {
        val pixels = IntArray(w * h)
        val distance = FloatArray(w * h)
        val angle = FloatArray(w * h)
        val core = FloatArray(w * h)
        val haze = FloatArray(w * h)

        init {
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val i = w * y + x
                    val dx = (x + 0.5f) - ox
                    val dy = oy - (y + 0.5f)
                    val d = hypot(dx, dy)
                    distance[i] = d
                    angle[i] = Math.toDegrees(atan2(abs(dx), dy).toDouble()).toFloat()
                    val c = d / (0.07f * cardW)
                    core[i] = exp(-(c * c))
                    val hz = d / (0.6f * cardW)
                    haze[i] = exp(-(hz * hz)) * 0.13f
                }
            }
        }

        fun fits(w: Int, h: Int, ox: Float, oy: Float): Boolean {
            return w == this.w && h == this.h && ox == this.ox && oy == this.oy
        }
    }

    companion object {
        const val SETTING_ON = "zeroxware_torch_on"
        const val SETTING_BEAM = "zeroxware_torch_beam"

        private const val CARD_WIDTH_DP = 232f
        private const val CARD_RATIO = 1.42f
        private const val ORIGIN_Y = 0.615f
        private const val FULL_REACH = 0.43f
        private const val TORCH_TOP = 0.668f
        private const val TORCH_BOTTOM = 0.845f
        private const val TORCH_HEAD = 0.112f
        private const val TORCH_HANDLE = 0.068f
        private const val TORCH_NECK = 0.27f
        private const val SUN_ANGLE = 15f
        private const val SUN_OFFSET_DP = 4f
        private const val DOT_SPACING_DP = 6.5f
        private const val DOT_RADIUS_DP = 1.05f
        private const val DEFAULT_BEAM = 46
        private const val MIN_BEAM = 24f
        private const val MAX_BEAM = 64f
        private const val BEAM_SOFTNESS = 9f
        private const val BEAM_PER_WIDTH = 70f
        private const val REACH_PER_HEIGHT = 0.45f
        private const val GLOW_SCALE = 0.33333334f
        private const val OFF_ARCS = 0.3f
        private const val APPEAR_MS = 420L
        private const val SETTLE_MS = 160L
        private const val SEND_MS = 16L

        private const val ARC = 0xFFE2E0F7.toInt()
        private const val DOTS = 0xB3FFFFFF.toInt()
        private const val TORCH_ON = 0xFFDCDAF6.toInt()
        private const val TORCH_OFF = 0xFF8E8E93.toInt()

        private fun lerp(a: Float, b: Float, t: Float): Float = a + ((b - a) * t)

        private fun smooth(edge0: Float, edge1: Float, x: Float): Float {
            val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
            return t * t * (3f - 2f * t)
        }
    }
}
