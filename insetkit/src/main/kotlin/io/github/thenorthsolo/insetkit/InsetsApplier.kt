package io.github.thenorthsolo.insetkit

import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.Insets
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Applies the insets of an [InsetsSpec] to a view.
 *
 * While the keyboard animates, the final insets that arrive at the start of the animation are held back, and the
 * insets of each animation frame are applied instead. The final insets are applied when the animation ends.
 *
 * Insets can arrive before the layout direction of the view is resolved. If the direction turns out to be different
 * after the next layout, the insets are applied again, so start and end land on the right sides.
 */
internal class InsetsApplier(
    private val view: View,
    private val spec: InsetsSpec,
) : OnApplyWindowInsetsListener, View.OnLayoutChangeListener, View.OnAttachStateChangeListener {

    /** The layout direction the insets were last applied with, or `null` before the first insets. */
    private var appliedRtl: Boolean? = null

    /** The last insets the view received, held back while the keyboard animates. */
    private var lastInsets: WindowInsetsCompat? = null

    /** The number of keyboard animations that are running. */
    private var runningImeAnimations = 0

    /** The callback that follows the keyboard animation, or `null` if this spec doesn't. */
    val imeAnimationCallback: WindowInsetsAnimationCompat.Callback? =
        if (spec.animateIme && (spec.appliedTypes and WindowInsetsCompat.Type.ime()) != 0) ImeCallback() else null

    override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
        lastInsets = insets
        if (runningImeAnimations == 0) apply(insets)
        return if (spec.consume) consumeApplied(insets) else insets
    }

    /** Sets the padding and margins of the view for [insets]. */
    fun apply(insets: WindowInsetsCompat) {
        val state = InitialState.of(view)
        val rtl = view.isRtl
        appliedRtl = rtl

        if (spec.hasPadding) {
            val padding = state.padding
            view.setPaddingRelative(
                padding.start + insets.side(spec.padding[SIDE_START], SIDE_START, rtl),
                padding.top + insets.side(spec.padding[SIDE_TOP], SIDE_TOP, rtl),
                padding.end + insets.side(spec.padding[SIDE_END], SIDE_END, rtl),
                padding.bottom + insets.side(spec.padding[SIDE_BOTTOM], SIDE_BOTTOM, rtl),
            )
        }

        if (spec.hasMargin) {
            val params = view.layoutParams as? ViewGroup.MarginLayoutParams
                ?: throw IllegalStateException(
                    "InsetKit: margin() needs ViewGroup.MarginLayoutParams, but $view has ${view.layoutParams}. " +
                        "Use padding() instead, or put the view in a parent whose layout parameters have margins.",
                )
            val margins = state.margins(params)
            val start = margins.start + insets.side(spec.margin[SIDE_START], SIDE_START, rtl)
            val top = margins.top + insets.side(spec.margin[SIDE_TOP], SIDE_TOP, rtl)
            val end = margins.end + insets.side(spec.margin[SIDE_END], SIDE_END, rtl)
            val bottom = margins.bottom + insets.side(spec.margin[SIDE_BOTTOM], SIDE_BOTTOM, rtl)
            if (params.marginStart != start || params.topMargin != top || params.marginEnd != end ||
                params.bottomMargin != bottom
            ) {
                params.marginStart = start
                params.topMargin = top
                params.marginEnd = end
                params.bottomMargin = bottom
                // Setting the layout parameters again resolves the relative margins and requests a layout.
                view.layoutParams = params
            }
        }
    }

    override fun onLayoutChange(
        v: View,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        oldLeft: Int,
        oldTop: Int,
        oldRight: Int,
        oldBottom: Int,
    ) {
        val insets = lastInsets ?: return
        if (runningImeAnimations == 0 && appliedRtl != null && appliedRtl != view.isRtl) apply(insets)
    }

    override fun onViewAttachedToWindow(v: View): Unit = Unit

    override fun onViewDetachedFromWindow(v: View) {
        // A keyboard animation that is running when the view is detached may never report its end.
        runningImeAnimations = 0
    }

    private val View.isRtl: Boolean
        get() = ViewCompat.getLayoutDirection(this) == ViewCompat.LAYOUT_DIRECTION_RTL

    /** Returns [insets] with the types this view applied set to zero. */
    private fun consumeApplied(insets: WindowInsetsCompat): WindowInsetsCompat {
        val builder = WindowInsetsCompat.Builder(insets)
        var remaining = spec.appliedTypes
        while (remaining != 0) {
            val type = Integer.lowestOneBit(remaining)
            builder.setInsets(type, Insets.NONE)
            remaining = remaining and type.inv()
        }
        return builder.build()
    }

    private inner class ImeCallback : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {

        override fun onPrepare(animation: WindowInsetsAnimationCompat) {
            if (animation.isIme) runningImeAnimations++
        }

        override fun onProgress(
            insets: WindowInsetsCompat,
            runningAnimations: MutableList<WindowInsetsAnimationCompat>,
        ): WindowInsetsCompat {
            if (runningImeAnimations > 0 && runningAnimations.any { it.isIme }) apply(insets)
            return insets
        }

        override fun onEnd(animation: WindowInsetsAnimationCompat) {
            if (!animation.isIme || runningImeAnimations == 0) return
            runningImeAnimations--
            if (runningImeAnimations == 0) lastInsets?.let(::apply)
        }

        private val WindowInsetsAnimationCompat.isIme: Boolean
            get() = (typeMask and WindowInsetsCompat.Type.ime()) != 0
    }
}

/** Returns the inset of the [types] on [side] of a view, where start and end follow the layout direction. */
internal fun WindowInsetsCompat.side(types: Int, side: Int, rtl: Boolean): Int {
    if (types == 0) return 0
    val insets = getInsets(types)
    return when (side) {
        SIDE_START -> if (rtl) insets.right else insets.left
        SIDE_TOP -> insets.top
        SIDE_END -> if (rtl) insets.left else insets.right
        else -> insets.bottom
    }
}
