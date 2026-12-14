package io.github.thenorthsolo.insetkit

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/**
 * Runs on Android 10, where androidx emulates per-type insets. Uses the status bar and the left and right system bar
 * insets, which come through from test insets on this version.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [29])
class CompatInsetsTest {

    private lateinit var activity: Activity
    private lateinit var view: View

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        activity.applicationInfo.flags = activity.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        val parent = FrameLayout(activity)
        activity.setContentView(parent)
        view = View(activity).apply { setPadding(10, 20, 30, 40) }
        parent.addView(view, FrameLayout.LayoutParams(100, 100).apply { setMargins(1, 2, 3, 4) })
    }

    @Test
    fun paddingAndMargins() {
        view.applyInsets {
            padding(statusBars, Sides.TOP)
            margin(systemBars, Sides.HORIZONTAL)
        }

        repeat(2) { dispatch(insets(Insets.of(5, 24, 7, 0))) }

        assertEquals(listOf(10, 20 + 24, 30, 40), listOf(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom))
        val params = view.layoutParams as ViewGroup.MarginLayoutParams
        assertEquals(1 + 5, params.leftMargin)
        assertEquals(3 + 7, params.rightMargin)
    }

    @Test
    fun rightToLeft() {
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.setPaddingRelative(10, 20, 30, 40)
        view.applyInsets { padding(systemBars, Sides.START) }

        dispatch(insets(Insets.of(5, 0, 7, 0)))
        activity.window.decorView.let {
            it.measure(
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
            )
            it.layout(0, 0, 400, 800)
        }

        assertEquals(10 + 7, view.paddingStart)
        assertEquals(10 + 7, view.paddingRight)
    }

    @Test
    fun consume() {
        view.applyInsets {
            padding(statusBars, Sides.TOP)
            consume = true
        }

        val applier = view.getTag(R.id.insetkit_applier) as InsetsApplier
        val result = applier.onApplyWindowInsets(view, insets(Insets.of(0, 24, 0, 0)))

        assertEquals(0, result.getInsets(Type.statusBars()).top)
    }

    @Test
    fun removeRestores() {
        val handle = view.applyInsets { padding(statusBars, Sides.TOP) }
        dispatch(insets(Insets.of(0, 24, 0, 0)))

        handle.remove()

        assertEquals(20, view.paddingTop)
    }

    private fun dispatch(insets: WindowInsetsCompat) {
        ViewCompat.dispatchApplyWindowInsets(view, insets)
    }

    /** Insets with a status bar of [bars].top and side system bars of [bars].left and [bars].right. */
    private fun insets(bars: Insets): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(Type.statusBars(), Insets.of(0, bars.top, 0, 0))
        .setInsets(Type.navigationBars(), Insets.of(bars.left, 0, bars.right, 0))
        .build()
}
