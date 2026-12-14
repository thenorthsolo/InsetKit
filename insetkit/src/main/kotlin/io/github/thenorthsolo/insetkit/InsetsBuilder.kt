package io.github.thenorthsolo.insetkit

/** Marks the InsetKit DSL, so builder calls of an outer scope can't be called from an inner one by mistake. */
@DslMarker
public annotation class InsetKitDsl

/**
 * Describes which window insets a view applies, and how.
 *
 * Each call adds inset types to the given sides. A side that gets several types uses the largest inset of those
 * types, so `padding(systemBars + ime, Sides.BOTTOM)` keeps the content above both the navigation bar and the
 * keyboard. The view's own padding and margins are kept: insets are added on top of the values the view had before
 * the first insets were applied.
 *
 * ```
 * recyclerView.applyInsets {
 *     padding(systemBars + displayCutout, Sides.HORIZONTAL + Sides.BOTTOM)
 * }
 * inputBar.applyInsets {
 *     margin(navigationBars + ime, Sides.BOTTOM)
 * }
 * ```
 */
@InsetKitDsl
public class InsetsBuilder internal constructor() {

    private val padding = IntArray(SIDE_COUNT)
    private val margin = IntArray(SIDE_COUNT)

    /** The status bars. */
    public val statusBars: InsetTypes get() = InsetTypes.statusBars

    /** The navigation bars. */
    public val navigationBars: InsetTypes get() = InsetTypes.navigationBars

    /** The caption bar of a freeform window. */
    public val captionBar: InsetTypes get() = InsetTypes.captionBar

    /** The status bars, the navigation bars and the caption bar. */
    public val systemBars: InsetTypes get() = InsetTypes.systemBars

    /** The software keyboard (input method). */
    public val ime: InsetTypes get() = InsetTypes.ime

    /** The display cutout, such as a camera notch or hole. */
    public val displayCutout: InsetTypes get() = InsetTypes.displayCutout

    /** The areas where the system handles gestures, such as back swipes from the screen edges. */
    public val systemGestures: InsetTypes get() = InsetTypes.systemGestures

    /** The areas where system gestures always win, such as the home gesture handle. */
    public val mandatorySystemGestures: InsetTypes get() = InsetTypes.mandatorySystemGestures

    /** The areas where the system bars react to taps. */
    public val tappableElement: InsetTypes get() = InsetTypes.tappableElement

    /** The system bars and the display cutout. */
    public val safeContent: InsetTypes get() = InsetTypes.safeContent

    /**
     * Whether the view follows the keyboard frame by frame while it opens and closes, when [ime] is applied to any
     * side. If `false`, the view jumps to its final position when the keyboard animation starts. Defaults to `true`.
     */
    public var animateIme: Boolean = true

    /**
     * Whether the inset types this view applies are consumed, so the views inside it don't apply them again.
     * Defaults to `false`.
     */
    public var consume: Boolean = false

    /** Adds the insets of [types] to the padding of the view on [sides]. */
    @JvmOverloads
    public fun padding(types: InsetTypes, sides: Sides = Sides.ALL): InsetsBuilder = apply { add(padding, types, sides) }

    /**
     * Adds the insets of [types] to the margins of the view on [sides]. The view's layout parameters have to be
     * [android.view.ViewGroup.MarginLayoutParams].
     */
    @JvmOverloads
    public fun margin(types: InsetTypes, sides: Sides = Sides.ALL): InsetsBuilder = apply { add(margin, types, sides) }

    private fun add(target: IntArray, types: InsetTypes, sides: Sides) {
        for (side in 0 until SIDE_COUNT) {
            if ((sides.mask and (1 shl side)) != 0) target[side] = target[side] or types.mask
        }
    }

    internal fun build(): InsetsSpec = InsetsSpec(
        padding = padding.copyOf(),
        margin = margin.copyOf(),
        animateIme = animateIme,
        consume = consume,
    )
}

/** The index of each side in [InsetsSpec] arrays; the bit of a side in [Sides.mask] is `1 shl index`. */
internal const val SIDE_START = 0
internal const val SIDE_TOP = 1
internal const val SIDE_END = 2
internal const val SIDE_BOTTOM = 3
internal const val SIDE_COUNT = 4

/** An immutable description of how a view applies insets. Each array holds the type mask of each side. */
internal class InsetsSpec(
    val padding: IntArray,
    val margin: IntArray,
    val animateIme: Boolean,
    val consume: Boolean,
) {
    val hasPadding: Boolean = padding.any { it != 0 }
    val hasMargin: Boolean = margin.any { it != 0 }

    /** All inset types this spec applies on any side. */
    val appliedTypes: Int = (padding + margin).fold(0) { acc, mask -> acc or mask }
}
