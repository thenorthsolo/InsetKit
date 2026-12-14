package io.github.thenorthsolo.insetkit

import androidx.core.view.WindowInsetsCompat

/**
 * A set of window inset types, such as the status bars or the keyboard.
 *
 * Combine types with `+`. When a side uses several types, it gets the largest inset of those types on that side.
 *
 * ```
 * view.applyInsets {
 *     padding(InsetTypes.systemBars + InsetTypes.ime, Sides.BOTTOM)
 * }
 * ```
 *
 * @property mask The [WindowInsetsCompat.Type] bit mask of these types.
 */
public class InsetTypes private constructor(public val mask: Int) {

    /** Returns the types in this set and in [other]. */
    public operator fun plus(other: InsetTypes): InsetTypes = InsetTypes(mask or other.mask)

    /** Returns the types in this set that are not in [other]. */
    public operator fun minus(other: InsetTypes): InsetTypes = InsetTypes(mask and other.mask.inv())

    /** Whether every type in [other] is in this set. */
    public operator fun contains(other: InsetTypes): Boolean = (other.mask and mask) == other.mask

    /** Whether this set has no types. */
    public val isEmpty: Boolean get() = mask == 0

    override fun equals(other: Any?): Boolean = other is InsetTypes && other.mask == mask

    override fun hashCode(): Int = mask

    override fun toString(): String {
        if (isEmpty) return "InsetTypes(none)"
        val names = NAMED.filter { (type, _) -> (type.mask and mask) != 0 }.map { it.second }
        return "InsetTypes(${names.joinToString(" + ")})"
    }

    public companion object {
        /** No inset types. */
        @JvmField public val NONE: InsetTypes = InsetTypes(0)

        /** Returns the inset types of a [WindowInsetsCompat.Type] bit [mask]. */
        @JvmStatic public fun of(mask: Int): InsetTypes = InsetTypes(mask)

        /** The status bars. */
        @JvmStatic @get:JvmName("statusBars")
        public val statusBars: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.statusBars())

        /** The navigation bars. */
        @JvmStatic @get:JvmName("navigationBars")
        public val navigationBars: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.navigationBars())

        /** The caption bar of a freeform window. */
        @JvmStatic @get:JvmName("captionBar")
        public val captionBar: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.captionBar())

        /** The status bars, the navigation bars and the caption bar. */
        @JvmStatic @get:JvmName("systemBars")
        public val systemBars: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.systemBars())

        /** The software keyboard (input method). */
        @JvmStatic @get:JvmName("ime")
        public val ime: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.ime())

        /** The display cutout, such as a camera notch or hole. */
        @JvmStatic @get:JvmName("displayCutout")
        public val displayCutout: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.displayCutout())

        /** The areas where the system handles gestures, such as back swipes from the screen edges. */
        @JvmStatic @get:JvmName("systemGestures")
        public val systemGestures: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.systemGestures())

        /** The areas where system gestures always win, such as the home gesture handle. */
        @JvmStatic
        @get:JvmName("mandatorySystemGestures")
        public val mandatorySystemGestures: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.mandatorySystemGestures())

        /** The areas where the system bars react to taps. */
        @JvmStatic @get:JvmName("tappableElement")
        public val tappableElement: InsetTypes get() = InsetTypes(WindowInsetsCompat.Type.tappableElement())

        /**
         * The system bars and the display cutout. Content that has to stay fully visible, such as text and buttons,
         * usually needs these.
         */
        @JvmStatic @get:JvmName("safeContent")
        public val safeContent: InsetTypes get() = systemBars + displayCutout

        private val NAMED: List<Pair<InsetTypes, String>>
            get() = listOf(
                statusBars to "statusBars",
                navigationBars to "navigationBars",
                captionBar to "captionBar",
                ime to "ime",
                displayCutout to "displayCutout",
                systemGestures to "systemGestures",
                mandatorySystemGestures to "mandatorySystemGestures",
                tappableElement to "tappableElement",
            )
    }
}
