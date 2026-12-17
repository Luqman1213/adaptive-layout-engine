package adaptive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowTest {

    @Test
    fun `width breakpoints follow Material 3`() {
        assertEquals(SizeClass.Compact, SizeClass.ofWidth(599))
        assertEquals(SizeClass.Medium, SizeClass.ofWidth(600))
        assertEquals(SizeClass.Medium, SizeClass.ofWidth(839))
        assertEquals(SizeClass.Expanded, SizeClass.ofWidth(840))
    }

    @Test
    fun `height breakpoints follow Material 3`() {
        assertEquals(SizeClass.Compact, SizeClass.ofHeight(479))
        assertEquals(SizeClass.Medium, SizeClass.ofHeight(480))
        assertEquals(SizeClass.Expanded, SizeClass.ofHeight(900))
    }

    @Test
    fun `orientation is derived from the window, not the device`() {
        assertEquals(Orientation.Portrait, Devices.phonePortrait.orientation)
        assertEquals(Orientation.Landscape, Devices.phoneLandscape.orientation)
        assertEquals(Orientation.Portrait, Devices.tabletSplitHalf.orientation)
    }

    @Test
    fun `a square window counts as landscape`() {
        assertEquals(Orientation.Landscape, WindowMetrics(600, 600).orientation)
    }

    @Test
    fun `an impossible window is rejected`() {
        assertFailsWith<IllegalArgumentException> { WindowMetrics(0, 800) }
        assertFailsWith<IllegalArgumentException> { WindowMetrics(400, -1) }
        assertFailsWith<IllegalArgumentException> { WindowMetrics(400, 800, fontScale = 0f) }
    }

    @Test
    fun `a fold outside the window is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            WindowMetrics(400, 800, FoldingFeature(FoldOrientation.Vertical, 900, 0, FoldState.Flat))
        }
        assertFailsWith<IllegalArgumentException> {
            WindowMetrics(400, 800, FoldingFeature(FoldOrientation.Horizontal, 900, 0, FoldState.Flat))
        }
    }

    @Test
    fun `large text mode turns on at 1_3`() {
        assertFalse(WindowMetrics(400, 800, fontScale = 1.29f).largeTextMode)
        assertTrue(WindowMetrics(400, 800, fontScale = 1.3f).largeTextMode)
    }

    @Test
    fun `posture is derived from the fold`() {
        assertEquals(Posture.Normal, Posture.of(Devices.phonePortrait))
        assertEquals(Posture.Normal, Posture.of(Devices.foldableOpenFlat))
        assertEquals(Posture.Book, Posture.of(Devices.foldableBook))
        assertEquals(Posture.TableTop, Posture.of(Devices.foldableTableTop))
        assertEquals(Posture.Separating, Posture.of(Devices.foldableWithHinge))
    }

    @Test
    fun `only a hinge with a physical gap occludes`() {
        assertFalse(FoldingFeature(FoldOrientation.Vertical, 400, 0, FoldState.Flat).occludes)
        assertTrue(FoldingFeature(FoldOrientation.Vertical, 400, 24, FoldState.Flat).occludes)
    }

    @Test
    fun `a negative hinge is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            FoldingFeature(FoldOrientation.Vertical, 400, -1, FoldState.Flat)
        }
        assertFailsWith<IllegalArgumentException> {
            FoldingFeature(FoldOrientation.Vertical, 0, 10, FoldState.Flat)
        }
    }
}
