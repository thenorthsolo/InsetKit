package io.github.thenorthsolo.insetkit

import android.app.Activity
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/**
 * Runs on Android 16. Before Android 11, androidx derives the navigation bar and keyboard insets from the real window,
 * so insets made up in a test only come through for some types there. [CompatInsetsTest] covers Android 10.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ApplyInsetsTest {

    private lateinit var activity: Activity
    private lateinit var parent: FrameLayout
    private lateinit var view: View

    @Before
    fun setUp() {
        activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        // Right-to-left layouts only take effect in apps that declare support for them.
        activity.applicationInfo.flags = activity.applicationInfo.flags or ApplicationInfo.FLAG_SUPPORTS_RTL
        parent = FrameLayout(activity)
        activity.setContentView(parent)
        view = View(activity).apply { setPadding(10, 20, 30, 40) }
        parent.addView(view, FrameLayout.LayoutParams(100, 100).apply { setMargins(1, 2, 3, 4) })
    }

    @Test
    fun paddingAddsInsetsToTheViewsOwnPadding() {
        view.applyInsets { padding(navigationBars, Sides.BOTTOM) }

        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))

        assertPadding(10, 20, 30, 40 + 48)
    }

    @Test
    fun sideUsesTheLargestInsetOfItsTypes() {
        view.applyInsets { padding(navigationBars + ime, Sides.BOTTOM) }

        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48), ime = Insets.of(0, 0, 0, 300)))
        assertPadding(10, 20, 30, 40 + 300)

        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))
        assertPadding(10, 20, 30, 40 + 48)
    }

    @Test
    fun onlyTheConfiguredSidesChange() {
        view.applyInsets {
            padding(statusBars, Sides.TOP)
            padding(systemBars, Sides.HORIZONTAL)
        }

        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(5, 0, 7, 48)))

        assertPadding(10 + 5, 20 + 24, 30 + 7, 40)
    }

    @Test
    fun repeatedInsetsDoNotAccumulate() {
        view.applyInsets { padding(statusBars, Sides.TOP) }

        repeat(3) { dispatch(insets(statusBars = Insets.of(0, 24, 0, 0))) }

        assertPadding(10, 20 + 24, 30, 40)
    }

    @Test
    fun applyingAgainKeepsTheOriginalPaddingAndUndoesSidesThatAreNoLongerConfigured() {
        view.applyInsets { padding(statusBars, Sides.TOP) }
        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)))

        view.applyInsets { padding(navigationBars, Sides.BOTTOM) }
        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)))

        assertPadding(10, 20, 30, 40 + 48)
    }

    @Test
    fun marginAddsInsetsToTheViewsOwnMargins() {
        view.applyInsets { margin(systemBars) }

        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)))

        val params = view.layoutParams as ViewGroup.MarginLayoutParams
        assertEquals(1, params.leftMargin)
        assertEquals(2 + 24, params.topMargin)
        assertEquals(3, params.rightMargin)
        assertEquals(4 + 48, params.bottomMargin)
        assertPadding(10, 20, 30, 40)
    }

    @Test
    fun marginWithoutMarginLayoutParamsExplainsTheProblem() {
        view.layoutParams = ViewGroup.LayoutParams(100, 100)
        view.applyInsets { margin(navigationBars, Sides.BOTTOM) }

        val error = assertThrows(IllegalStateException::class.java) {
            dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))
        }
        assertTrue(error.message!!.contains("MarginLayoutParams"))
    }

    @Test
    fun startAndEndFollowTheLayoutDirection() {
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        view.setPaddingRelative(10, 20, 30, 40)
        layOut()
        view.applyInsets { padding(systemBars, Sides.START) }

        dispatch(insets(navigationBars = Insets.of(5, 0, 7, 0)))

        // In a right-to-left layout the start side is on the right, so it gets the right inset.
        assertEquals(10 + 7, view.paddingStart)
        assertEquals(30, view.paddingEnd)
        assertEquals(10 + 7, view.paddingRight)
    }

    @Test
    fun insetsAreAppliedAgainWhenTheLayoutDirectionIsResolvedAfterThem() {
        // A detached view, so the test window doesn't dispatch its own insets during layout.
        val detached = View(activity).apply { setPadding(10, 20, 30, 40) }
        detached.applyInsets { padding(systemBars, Sides.START) }
        ViewCompat.dispatchApplyWindowInsets(detached, insets(navigationBars = Insets.of(5, 0, 7, 0)))
        assertEquals(10 + 5, detached.paddingLeft)

        detached.layoutDirection = View.LAYOUT_DIRECTION_RTL
        detached.measure(
            View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY),
        )
        detached.layout(0, 0, 100, 100)

        assertEquals(10 + 7, detached.paddingStart)
        assertEquals(10 + 7, detached.paddingRight)
        assertEquals(30, detached.paddingLeft)
    }

    @Test
    fun consumeRemovesTheAppliedTypesForTheViewsInside() {
        view.applyInsets {
            padding(statusBars, Sides.TOP)
            consume = true
        }

        val result = dispatchToListener(
            insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)),
        )

        assertEquals(Insets.NONE, result.getInsets(Type.statusBars()))
        assertEquals(Insets.of(0, 0, 0, 48), result.getInsets(Type.navigationBars()))
    }

    @Test
    fun insetsArePassedOnUnchangedByDefault() {
        view.applyInsets { padding(statusBars, Sides.TOP) }

        val result = dispatchToListener(insets(statusBars = Insets.of(0, 24, 0, 0)))

        assertEquals(Insets.of(0, 24, 0, 0), result.getInsets(Type.statusBars()))
    }

    @Test
    fun removeRestoresPaddingAndMarginsAndStopsApplyingInsets() {
        val handle = view.applyInsets {
            padding(statusBars, Sides.TOP)
            margin(navigationBars, Sides.BOTTOM)
        }
        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)))

        handle.remove()
        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0), navigationBars = Insets.of(0, 0, 0, 48)))

        assertFalse(handle.isActive)
        assertPadding(10, 20, 30, 40)
        assertEquals(4, (view.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin)
    }

    @Test
    fun removingAReplacedConfigurationDoesNothing() {
        val first = view.applyInsets { padding(statusBars, Sides.TOP) }
        val second = view.applyInsets { padding(navigationBars, Sides.BOTTOM) }

        first.remove()
        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))

        assertFalse(first.isActive)
        assertTrue(second.isActive)
        assertPadding(10, 20, 30, 40 + 48)
    }

    @Test
    fun viewFollowsTheKeyboardAnimation() {
        view.applyInsets { padding(navigationBars + ime, Sides.BOTTOM) }
        val callback = imeCallback()
        val animation = WindowInsetsAnimationCompat(Type.ime(), null, 250)
        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))

        // The final insets arrive when the animation starts. They are held back until it ends.
        callback.onPrepare(animation)
        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48), ime = Insets.of(0, 0, 0, 300)))
        assertPadding(10, 20, 30, 40 + 48)

        callback.onProgress(
            insets(navigationBars = Insets.of(0, 0, 0, 48), ime = Insets.of(0, 0, 0, 150)),
            mutableListOf(animation),
        )
        assertPadding(10, 20, 30, 40 + 150)

        callback.onEnd(animation)
        assertPadding(10, 20, 30, 40 + 300)
    }

    @Test
    fun detachingDuringTheKeyboardAnimationDoesNotHoldBackLaterInsets() {
        view.applyInsets { padding(navigationBars + ime, Sides.BOTTOM) }
        imeCallback().onPrepare(WindowInsetsAnimationCompat(Type.ime(), null, 250))

        parent.removeView(view)
        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))

        assertPadding(10, 20, 30, 40 + 48)
    }

    @Test
    fun otherAnimationsDoNotHoldBackInsets() {
        view.applyInsets { padding(navigationBars + ime, Sides.BOTTOM) }
        val callback = imeCallback()
        val animation = WindowInsetsAnimationCompat(Type.statusBars(), null, 250)

        callback.onPrepare(animation)
        dispatch(insets(navigationBars = Insets.of(0, 0, 0, 48)))

        assertPadding(10, 20, 30, 40 + 48)
        callback.onEnd(animation)
    }

    @Test
    fun keyboardAnimationIsNotFollowedWhenDisabled() {
        view.applyInsets {
            padding(navigationBars + ime, Sides.BOTTOM)
            animateIme = false
        }

        assertNull(applier().imeAnimationCallback)
        dispatch(insets(ime = Insets.of(0, 0, 0, 300)))
        assertPadding(10, 20, 30, 40 + 300)
    }

    @Test
    fun keyboardAnimationIsNotFollowedWithoutImeInsets() {
        view.applyInsets { padding(systemBars) }

        assertNull(applier().imeAnimationCallback)
    }

    @Test
    fun doOnApplyWindowInsetsPassesTheInitialPadding() {
        var received: Edges? = null
        view.doOnApplyWindowInsets { v, insets, initialPadding ->
            received = initialPadding
            v.setPadding(0, initialPadding.top + insets.getInsets(Type.statusBars()).top, 0, 0)
            insets
        }

        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0)))
        dispatch(insets(statusBars = Insets.of(0, 24, 0, 0)))

        assertEquals(Edges(10, 20, 30, 40), received)
        assertEquals(20 + 24, view.paddingTop)
    }

    @Test
    fun insetsAreRequestedWhenADetachedViewIsAttached() {
        val detached = View(activity)
        var calls = 0
        ViewCompat.setOnApplyWindowInsetsListener(detached) { _, insets ->
            calls++
            insets
        }
        detached.requestApplyInsetsWhenAttached()
        assertEquals(0, calls)

        parent.addView(detached)
        activity.window.decorView.let { it.measure(0, 0); it.layout(0, 0, 100, 100) }
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertTrue("Insets were not dispatched after attaching", calls > 0)
    }

    @Test
    fun debugOverlayIsAddedOnceAndRemoved() {
        val overlay = InsetKit.showDebugOverlay(activity)

        assertSame(overlay, InsetKit.showDebugOverlay(activity))
        assertNotNull(activity.window.decorView.findViewById(R.id.insetkit_debug_overlay))
        overlay.layout(0, 0, 400, 800)
        overlay.draw(Canvas(Bitmap.createBitmap(400, 800, Bitmap.Config.ARGB_8888)))

        InsetKit.hideDebugOverlay(activity)
        assertNull(activity.window.decorView.findViewById(R.id.insetkit_debug_overlay))
    }

    private fun layOut() {
        val decor = activity.window.decorView
        decor.measure(
            View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY),
        )
        decor.layout(0, 0, 400, 800)
    }

    private fun applier(): InsetsApplier = view.getTag(R.id.insetkit_applier) as InsetsApplier

    private fun imeCallback(): WindowInsetsAnimationCompat.Callback = applier().imeAnimationCallback!!

    private fun dispatch(insets: WindowInsetsCompat) {
        ViewCompat.dispatchApplyWindowInsets(view, insets)
    }

    /** Calls the view's listener directly and returns the insets it passes on. */
    private fun dispatchToListener(insets: WindowInsetsCompat): WindowInsetsCompat =
        applier().onApplyWindowInsets(view, insets)

    private fun assertPadding(left: Int, top: Int, right: Int, bottom: Int) {
        assertEquals("padding", listOf(left, top, right, bottom),
            listOf(view.paddingLeft, view.paddingTop, view.paddingRight, view.paddingBottom))
    }

    private fun insets(
        statusBars: Insets = Insets.NONE,
        navigationBars: Insets = Insets.NONE,
        ime: Insets = Insets.NONE,
    ): WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(Type.statusBars(), statusBars)
        .setInsets(Type.navigationBars(), navigationBars)
        .setInsets(Type.ime(), ime)
        .setVisible(Type.ime(), ime != Insets.NONE)
        .build()
}
