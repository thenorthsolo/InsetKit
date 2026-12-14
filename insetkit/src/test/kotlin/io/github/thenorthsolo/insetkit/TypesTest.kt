package io.github.thenorthsolo.insetkit

import androidx.core.view.WindowInsetsCompat.Type
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TypesTest {

    @Test
    fun insetTypesCombine() {
        val types = InsetTypes.navigationBars + InsetTypes.ime

        assertEquals(Type.navigationBars() or Type.ime(), types.mask)
        assertTrue(InsetTypes.ime in types)
        assertFalse(InsetTypes.statusBars in types)
        assertEquals(InsetTypes.navigationBars, types - InsetTypes.ime)
        assertTrue(InsetTypes.NONE.isEmpty)
        assertEquals("InsetTypes(navigationBars + ime)", types.toString())
    }

    @Test
    fun systemBarsContainsEachBar() {
        assertTrue(InsetTypes.statusBars in InsetTypes.systemBars)
        assertTrue(InsetTypes.navigationBars in InsetTypes.systemBars)
        assertTrue(InsetTypes.displayCutout in InsetTypes.safeContent)
    }

    @Test
    fun sidesCombine() {
        assertEquals(Sides.START + Sides.END, Sides.HORIZONTAL)
        assertEquals(Sides.TOP + Sides.BOTTOM, Sides.VERTICAL)
        assertEquals(Sides.HORIZONTAL + Sides.VERTICAL, Sides.ALL)
        assertTrue(Sides.BOTTOM in Sides.VERTICAL)
        assertFalse(Sides.START in Sides.VERTICAL)
        assertEquals(Sides.START + Sides.TOP + Sides.END, Sides.ALL - Sides.BOTTOM)
        assertEquals("Sides(START + BOTTOM)", (Sides.START + Sides.BOTTOM).toString())
    }

    @Test
    fun builderAddsTypesPerSide() {
        val spec = InsetsBuilder().apply {
            padding(statusBars, Sides.TOP)
            padding(navigationBars + ime, Sides.BOTTOM)
            padding(displayCutout, Sides.HORIZONTAL + Sides.TOP)
        }.build()

        assertEquals(Type.displayCutout(), spec.padding[SIDE_START])
        assertEquals(Type.statusBars() or Type.displayCutout(), spec.padding[SIDE_TOP])
        assertEquals(Type.displayCutout(), spec.padding[SIDE_END])
        assertEquals(Type.navigationBars() or Type.ime(), spec.padding[SIDE_BOTTOM])
        assertTrue(spec.hasPadding)
        assertFalse(spec.hasMargin)
    }
}
