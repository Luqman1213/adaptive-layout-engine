package adaptive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PanesTest {

    @Test
    fun `panes fill the window exactly when there is no hinge`() {
        val panes = layoutPanes(Devices.tabletLandscape)
        assertEquals(2, panes.size)
        assertEquals(0, panes.first().startDp)
        assertEquals(Devices.tabletLandscape.widthDp, panes.last().endDp)
        assertTrue(validate(Devices.tabletLandscape, panes).isEmpty())
    }

    @Test
    fun `three panes also fill the window exactly`() {
        val panes = layoutPanes(Devices.desktop)
        assertEquals(listOf(PaneRole.List, PaneRole.Detail, PaneRole.Supporting), panes.map { it.role })
        assertEquals(Devices.desktop.widthDp, panes.last().endDp)
        assertEquals(0, panes.first().startDp)
        assertTrue(validate(Devices.desktop, panes).isEmpty())
    }

    @Test
    fun `no pane is ever drawn under an occluding hinge`() {
        val m = Devices.foldableWithHinge
        val panes = layoutPanes(m)
        val hinge = m.fold!!.positionDp until (m.fold!!.positionDp + m.fold!!.sizeDp)
        panes.forEach { pane ->
            assertTrue(pane.endDp <= hinge.first || pane.startDp > hinge.last,
                "${pane.role} spans ${pane.startDp}..${pane.endDp} across the hinge $hinge")
        }
        assertTrue(validate(m, panes).isEmpty())
    }

    @Test
    fun `the book posture puts one page either side of the crease`() {
        val panes = layoutPanes(Devices.foldableBook)
        assertEquals(2, panes.size)
        assertEquals(420, panes[0].sizeDp)
        assertEquals(420, panes[1].sizeDp)
        assertEquals(420, panes[1].startDp)
    }

    @Test
    fun `the table-top posture splits vertically around the crease`() {
        val m = Devices.foldableTableTop
        val panes = layoutPanes(m)
        assertEquals(2, panes.size)
        assertEquals(m.fold!!.positionDp, panes[0].sizeDp)
        assertEquals(m.heightDp, panes.last().endDp)
        assertTrue(validate(m, panes).isEmpty())
    }

    @Test
    fun `the detail pane never falls below a readable width`() {
        for (width in 600..1000 step 7) {
            val m = WindowMetrics(width, 900)
            val panes = layoutPanes(m)
            val detail = panes.firstOrNull { it.role == PaneRole.Detail } ?: continue
            assertTrue(detail.sizeDp >= PaneLimits.MIN_READING_DP,
                "detail pane is ${detail.sizeDp}dp in a ${width}dp window")
        }
    }

    @Test
    fun `every pane stays above the minimum across a wide sweep of widths`() {
        for (width in 320..1600 step 11) {
            for (height in listOf(600, 900, 1200)) {
                val m = WindowMetrics(width, height)
                val panes = layoutPanes(m)
                assertTrue(validate(m, panes).isEmpty(),
                    "${width}x$height: ${validate(m, panes)}")
            }
        }
    }

    @Test
    fun `a pane with no room is a build error, not a silent zero`() {
        assertFailsWith<IllegalArgumentException> {
            layoutPanes(WindowMetrics(400, 900), LayoutStrategy.ListDetail())
        }
        assertFailsWith<IllegalArgumentException> {
            layoutPanes(WindowMetrics(700, 900), LayoutStrategy.ListDetailSupporting())
        }
    }

    @Test
    fun `validate reports overlap and overflow`() {
        val m = WindowMetrics(800, 900)
        val overlapping = listOf(Pane(PaneRole.List, 0, 400), Pane(PaneRole.Detail, 300, 600))
        val problems = validate(m, overlapping)
        assertTrue(problems.any { it.contains("overlap") })
        assertTrue(problems.any { it.contains("outside") })
    }

    @Test
    fun `validate catches a pane placed under the hinge`() {
        val m = Devices.foldableWithHinge
        val bad = listOf(Pane(PaneRole.Primary, 0, m.widthDp))
        assertTrue(validate(m, bad).any { it.contains("under the hinge") })
    }
}
