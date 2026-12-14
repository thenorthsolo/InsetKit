package io.github.thenorthsolo.insetkit

import android.view.View
import android.view.ViewGroup

/**
 * Padding or margin values of a view, with [start] and [end] following its layout direction.
 */
public class Edges(
    public val start: Int,
    public val top: Int,
    public val end: Int,
    public val bottom: Int,
) {
    override fun equals(other: Any?): Boolean =
        other is Edges && other.start == start && other.top == top && other.end == end && other.bottom == bottom

    override fun hashCode(): Int = ((start * 31 + top) * 31 + end) * 31 + bottom

    override fun toString(): String = "Edges(start=$start, top=$top, end=$end, bottom=$bottom)"

    public companion object {
        /** The current padding of [view]. */
        @JvmStatic
        public fun paddingOf(view: View): Edges =
            Edges(view.paddingStart, view.paddingTop, view.paddingEnd, view.paddingBottom)

        /** The current margins of [params]. */
        @JvmStatic
        public fun marginsOf(params: ViewGroup.MarginLayoutParams): Edges =
            Edges(params.marginStart, params.topMargin, params.marginEnd, params.bottomMargin)
    }
}

/**
 * The padding and margins a view had before InsetKit first changed them.
 *
 * It is stored on the view, so applying insets again (for example after calling `applyInsets` a second time) adds the
 * insets to the original values instead of adding them twice.
 */
internal class InitialState private constructor(val padding: Edges) {

    private var margins: Edges? = null

    /** Returns the initial margins, reading them from [params] the first time. */
    fun margins(params: ViewGroup.MarginLayoutParams): Edges = margins ?: Edges.marginsOf(params).also { margins = it }

    /** Sets the view back to its initial padding and margins. */
    fun restore(view: View) {
        view.setPaddingRelative(padding.start, padding.top, padding.end, padding.bottom)
        val initialMargins = margins ?: return
        val params = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        params.marginStart = initialMargins.start
        params.topMargin = initialMargins.top
        params.marginEnd = initialMargins.end
        params.bottomMargin = initialMargins.bottom
        view.layoutParams = params
    }

    companion object {
        /** Returns the initial state stored on [view], capturing its current padding the first time. */
        fun of(view: View): InitialState =
            view.getTag(R.id.insetkit_initial_state) as? InitialState
                ?: InitialState(Edges.paddingOf(view)).also { view.setTag(R.id.insetkit_initial_state, it) }

        /** Restores and forgets the initial state of [view], if InsetKit stored one. */
        fun restoreAndClear(view: View) {
            (view.getTag(R.id.insetkit_initial_state) as? InitialState)?.restore(view)
            view.setTag(R.id.insetkit_initial_state, null)
        }
    }
}
