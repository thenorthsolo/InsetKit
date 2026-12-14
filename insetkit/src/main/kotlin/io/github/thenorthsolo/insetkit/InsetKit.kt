@file:JvmName("InsetKitViews")

package io.github.thenorthsolo.insetkit

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.WindowInsetsCompat

/** Configures an [InsetsBuilder]. For Java callers of [InsetKit.applyInsets]. */
public fun interface InsetsConfig {
    /** Adds the insets the view applies to [builder]. */
    public fun configure(builder: InsetsBuilder)
}

/**
 * Applies window insets to this view as padding or margins, keeping its own padding and margins.
 *
 * Calling this again on the same view replaces the earlier configuration. Insets are requested again when the view
 * is attached, so this works for views that aren't attached yet. It sets the view's
 * [androidx.core.view.OnApplyWindowInsetsListener], replacing any listener set before.
 *
 * ```
 * toolbar.applyInsets { padding(statusBars + displayCutout, Sides.TOP + Sides.HORIZONTAL) }
 * list.applyInsets { padding(navigationBars, Sides.BOTTOM) }
 * composer.applyInsets { margin(navigationBars + ime, Sides.BOTTOM) }
 * ```
 *
 * @return A handle that removes the configuration and restores the view's padding and margins.
 */
public fun View.applyInsets(block: InsetsBuilder.() -> Unit): InsetsHandle =
    InsetKit.applyInsets(this) { it.block() }

/**
 * Calls [block] whenever this view receives window insets, with the padding the view had when this was called.
 *
 * This is the low-level building block for layouts that [applyInsets] doesn't cover. [block] returns the insets
 * passed on to the views inside this one.
 */
public fun View.doOnApplyWindowInsets(
    block: (view: View, insets: WindowInsetsCompat, initialPadding: Edges) -> WindowInsetsCompat,
) {
    val initialPadding = Edges.paddingOf(this)
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets -> block(view, insets, initialPadding) }
    requestApplyInsetsWhenAttached()
}

/**
 * Requests that window insets are dispatched to this view: now if it is attached, otherwise once it is attached.
 *
 * [View.requestApplyInsets] does nothing on a view that isn't attached, which is a common reason why inset listeners
 * are never called.
 */
public fun View.requestApplyInsetsWhenAttached() {
    if (isAttachedToWindow) {
        ViewCompat.requestApplyInsets(this)
    } else {
        addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    v.removeOnAttachStateChangeListener(this)
                    ViewCompat.requestApplyInsets(v)
                }

                override fun onViewDetachedFromWindow(v: View): Unit = Unit
            },
        )
    }
}

/** Removes an [applyInsets] configuration from its view. */
public class InsetsHandle internal constructor(
    private val view: View,
    private val applier: InsetsApplier,
) {
    /** Whether this configuration is still applied to the view. */
    public val isActive: Boolean get() = view.getTag(R.id.insetkit_applier) === applier

    /**
     * Stops applying insets and restores the padding and margins the view had before InsetKit changed them. Does
     * nothing if the configuration was already removed or replaced by another [applyInsets] call.
     */
    public fun remove() {
        if (!isActive) return
        view.setTag(R.id.insetkit_applier, null)
        view.removeOnLayoutChangeListener(applier)
        view.removeOnAttachStateChangeListener(applier)
        ViewCompat.setOnApplyWindowInsetsListener(view, null)
        ViewCompat.setWindowInsetsAnimationCallback(view, null)
        InitialState.restoreAndClear(view)
    }
}

/** Entry points of InsetKit. Kotlin code can also use the [applyInsets] extension. */
public object InsetKit {

    /**
     * Applies window insets to [view] as padding or margins. See [View.applyInsets].
     *
     * ```java
     * InsetKit.applyInsets(list, insets -> insets.padding(InsetTypes.navigationBars(), Sides.BOTTOM));
     * ```
     */
    @JvmStatic
    public fun applyInsets(view: View, config: InsetsConfig): InsetsHandle {
        val spec = InsetsBuilder().also(config::configure).build()
        (view.getTag(R.id.insetkit_applier) as? InsetsApplier)?.let { previous ->
            view.removeOnLayoutChangeListener(previous)
            view.removeOnAttachStateChangeListener(previous)
            // Undo the earlier configuration, so sides it changed and the new one doesn't go back to their values.
            InitialState.of(view).restore(view)
        }
        val applier = InsetsApplier(view, spec)
        view.setTag(R.id.insetkit_applier, applier)
        view.addOnLayoutChangeListener(applier)
        view.addOnAttachStateChangeListener(applier)
        ViewCompat.setOnApplyWindowInsetsListener(view, applier)
        ViewCompat.setWindowInsetsAnimationCallback(view, applier.imeAnimationCallback)
        view.requestApplyInsetsWhenAttached()
        return InsetsHandle(view, applier)
    }

    /**
     * Makes insets reach every child of [root] on Android 10 and lower, the same as on Android 11 and higher.
     *
     * Before Android 11, a view that consumes insets stops them from reaching its siblings that come after it. Call
     * this once on the root of the layout, for example `InsetKit.installCompatDispatch(window.decorView)`.
     */
    @JvmStatic
    public fun installCompatDispatch(root: View) {
        ViewGroupCompat.installCompatInsetsDispatch(root)
    }

    /**
     * Draws the insets of [activity] on top of its content: status bars, navigation bars, display cutout, keyboard
     * and system gesture areas, each in its own color. Use it while moving an app to edge-to-edge to see which views
     * are covered. It doesn't take touches.
     *
     * @return The overlay view. Calling this again returns the overlay that is already shown.
     */
    @JvmStatic
    public fun showDebugOverlay(activity: Activity): View = InsetsDebugOverlay.show(activity)

    /** Removes the overlay of [showDebugOverlay], if it is shown. */
    @JvmStatic
    public fun hideDebugOverlay(activity: Activity) {
        InsetsDebugOverlay.hide(activity)
    }
}
