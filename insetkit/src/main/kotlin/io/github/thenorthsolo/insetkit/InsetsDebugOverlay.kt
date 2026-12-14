package io.github.thenorthsolo.insetkit

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat

/** A view that draws the window insets of the screen. See [InsetKit.showDebugOverlay]. */
@SuppressLint("ViewConstructor")
internal class InsetsDebugOverlay(context: Context) : View(context) {

    /** The insets drawn in the current frame. */
    private var insets: WindowInsetsCompat? = null

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(11f)
    }
    private val legendBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
    private val rect = RectF()

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, newInsets ->
            // Before Android 11 a sibling may have consumed the insets this view receives, so prefer the root insets.
            insets = ViewCompat.getRootWindowInsets(this) ?: newInsets
            invalidate()
            newInsets
        }
        ViewCompat.setWindowInsetsAnimationCallback(
            this,
            object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {
                override fun onProgress(
                    insets: WindowInsetsCompat,
                    runningAnimations: MutableList<WindowInsetsAnimationCompat>,
                ): WindowInsetsCompat {
                    this@InsetsDebugOverlay.insets = insets
                    invalidate()
                    return insets
                }

                override fun onEnd(animation: WindowInsetsAnimationCompat) {
                    this@InsetsDebugOverlay.insets = ViewCompat.getRootWindowInsets(this@InsetsDebugOverlay)
                    invalidate()
                }
            },
        )
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        insets = ViewCompat.getRootWindowInsets(this)
        requestApplyInsetsWhenAttached()
    }

    override fun onDraw(canvas: Canvas) {
        val current = insets ?: ViewCompat.getRootWindowInsets(this) ?: return
        for (layer in LAYERS) {
            fill.color = layer.color
            if (layer.type == WindowInsetsCompat.Type.displayCutout()) {
                current.displayCutout?.boundingRects?.forEach { drawRect(canvas, it) }
            } else {
                drawEdges(canvas, current.getInsets(layer.type))
            }
        }
        drawLegend(canvas, current)
    }

    /** Fills the bands that [edges] cover along the edges of the view. */
    private fun drawEdges(canvas: Canvas, edges: Insets) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (edges.top > 0) canvas.drawRect(0f, 0f, w, edges.top.toFloat(), fill)
        if (edges.bottom > 0) canvas.drawRect(0f, h - edges.bottom, w, h, fill)
        if (edges.left > 0) canvas.drawRect(0f, 0f, edges.left.toFloat(), h, fill)
        if (edges.right > 0) canvas.drawRect(w - edges.right, 0f, w, h, fill)
    }

    private fun drawRect(canvas: Canvas, bounds: Rect) {
        rect.set(bounds)
        canvas.drawRect(rect, fill)
    }

    /** Draws the name, color and size of each inset type below the status bar. */
    private fun drawLegend(canvas: Canvas, current: WindowInsetsCompat) {
        val padding = dp(6f)
        val lineHeight = text.textSize * 1.4f
        val lines = LAYERS.map { layer ->
            val edges = current.getInsets(layer.type)
            layer to "${layer.name}  l${edges.left} t${edges.top} r${edges.right} b${edges.bottom}"
        }
        val width = lines.maxOf { text.measureText(it.second) } + padding * 3 + text.textSize
        val top = current.getInsets(WindowInsetsCompat.Type.systemBars()).top + padding
        val left = current.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            .left + padding
        rect.set(left, top, left + width, top + lines.size * lineHeight + padding)
        canvas.drawRoundRect(rect, padding, padding, legendBackground)
        lines.forEachIndexed { index, (layer, label) ->
            val baseline = top + padding + (index + 0.75f) * lineHeight
            fill.color = layer.color or 0xFF000000.toInt()
            canvas.drawRect(left + padding, baseline - text.textSize * 0.8f, left + padding + text.textSize * 0.8f, baseline, fill)
            canvas.drawText(label, left + padding * 2 + text.textSize, baseline, text)
        }
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private class Layer(val name: String, val type: Int, val color: Int)

    companion object {
        /** The inset types drawn, bottom layer first. */
        private val LAYERS = listOf(
            Layer("systemGestures", WindowInsetsCompat.Type.systemGestures(), 0x40AA00FF),
            Layer("navigationBars", WindowInsetsCompat.Type.navigationBars(), 0x660066FF),
            Layer("statusBars", WindowInsetsCompat.Type.statusBars(), 0x66FF3300),
            Layer("displayCutout", WindowInsetsCompat.Type.displayCutout(), 0x88FFCC00.toInt()),
            Layer("ime", WindowInsetsCompat.Type.ime(), 0x6600CC66),
        )

        fun show(activity: Activity): View {
            val decor = activity.window.decorView as ViewGroup
            decor.findViewById<View>(R.id.insetkit_debug_overlay)?.let { return it }
            val overlay = InsetsDebugOverlay(activity).apply { id = R.id.insetkit_debug_overlay }
            decor.addView(
                overlay,
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
            )
            return overlay
        }

        fun hide(activity: Activity) {
            val decor = activity.window.decorView as ViewGroup
            decor.findViewById<View>(R.id.insetkit_debug_overlay)?.let(decor::removeView)
        }
    }
}
