package io.github.thenorthsolo.insetkit

/**
 * A set of view sides. [START] and [END] follow the layout direction of the view.
 *
 * Combine sides with `+`, for example `Sides.HORIZONTAL + Sides.BOTTOM`.
 */
public class Sides private constructor(internal val mask: Int) {

    /** Returns the sides in this set and in [other]. */
    public operator fun plus(other: Sides): Sides = Sides(mask or other.mask)

    /** Returns the sides in this set that are not in [other]. */
    public operator fun minus(other: Sides): Sides = Sides(mask and other.mask.inv())

    /** Whether every side in [other] is in this set. */
    public operator fun contains(other: Sides): Boolean = (other.mask and mask) == other.mask

    override fun equals(other: Any?): Boolean = other is Sides && other.mask == mask

    override fun hashCode(): Int = mask

    override fun toString(): String {
        val names = buildList {
            if (START in this@Sides) add("START")
            if (TOP in this@Sides) add("TOP")
            if (END in this@Sides) add("END")
            if (BOTTOM in this@Sides) add("BOTTOM")
        }
        return "Sides(${names.joinToString(" + ").ifEmpty { "none" }})"
    }

    public companion object {
        /** The start side: left in a left-to-right layout, right in a right-to-left layout. */
        @JvmField public val START: Sides = Sides(1)

        /** The top side. */
        @JvmField public val TOP: Sides = Sides(2)

        /** The end side: right in a left-to-right layout, left in a right-to-left layout. */
        @JvmField public val END: Sides = Sides(4)

        /** The bottom side. */
        @JvmField public val BOTTOM: Sides = Sides(8)

        /** The start and end sides. */
        @JvmField public val HORIZONTAL: Sides = Sides(1 or 4)

        /** The top and bottom sides. */
        @JvmField public val VERTICAL: Sides = Sides(2 or 8)

        /** All four sides. */
        @JvmField public val ALL: Sides = Sides(1 or 2 or 4 or 8)
    }
}
