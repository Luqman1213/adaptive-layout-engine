package adaptive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LayoutTest {

    @Test
    fun `a phone is always one pane`() {
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.phonePortrait))
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.phoneLandscape))
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.foldableClosed))
    }

    @Test
    fun `a tablet shows list and detail`() {
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(Devices.tabletPortrait))
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(Devices.tabletLandscape))
    }

    @Test
    fun `a wide desktop window earns a third pane`() {
        assertIs<LayoutStrategy.ListDetailSupporting>(chooseLayout(Devices.desktop))
        assertEquals(3, chooseLayout(Devices.desktop).paneCount)
    }

    @Test
    fun `a half-open book posture beats the width rule`() {
        assertEquals(LayoutStrategy.BookTwoPage, chooseLayout(Devices.foldableBook))
    }

    @Test
    fun `table-top posture splits above and below the crease even on a wide window`() {
        assertEquals(LayoutStrategy.TableTopSplit, chooseLayout(Devices.foldableTableTop))
    }

    @Test
    fun `a flat fold is ignored and width decides`() {
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(Devices.foldableOpenFlat))
    }

    @Test
    fun `large text drops back to a single pane even on a tablet`() {
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.tabletLargeText))
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.phoneLargeText))
    }

    @Test
    fun `a wide but very short window stays single pane`() {
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.freeformShort))
    }

    @Test
    fun `split screen is treated by its own width, not the tablet it runs on`() {
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(Devices.tabletSplitHalf))
        assertEquals(LayoutStrategy.SinglePane, chooseLayout(Devices.tabletSlideOver))
    }

    @Test
    fun `multi-window never gets the third pane`() {
        val wideSplit = WindowMetrics(1300, 900, inMultiWindow = true)
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(wideSplit))
        assertIs<LayoutStrategy.ListDetailSupporting>(chooseLayout(wideSplit.copy(inMultiWindow = false)))
    }

    @Test
    fun `rotation changes the layout only through the resulting width`() {
        val portrait = WindowMetrics(600, 900)
        val landscape = WindowMetrics(900, 600)
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(portrait))
        assertIs<LayoutStrategy.ListDetail>(chooseLayout(landscape))
    }

    @Test
    fun `navigation follows width`() {
        assertEquals(NavigationType.BottomBar, chooseNavigation(Devices.phonePortrait))
        assertEquals(NavigationType.NavigationRail, chooseNavigation(Devices.tabletPortrait))
        assertEquals(NavigationType.PermanentDrawer, chooseNavigation(Devices.desktop))
        assertEquals(NavigationType.BottomBar, chooseNavigation(Devices.tabletSlideOver))
    }

    @Test
    fun `an unusable pane weight is rejected at construction`() {
        kotlin.test.assertFailsWith<IllegalArgumentException> { LayoutStrategy.ListDetail(0.9f) }
        kotlin.test.assertFailsWith<IllegalArgumentException> {
            LayoutStrategy.ListDetailSupporting(0.4f, 0.4f)
        }
    }

    @Test
    fun `every catalogue window produces a decision without throwing`() {
        Devices.all.forEach { (name, metrics) ->
            val strategy = chooseLayout(metrics)
            assertTrue(strategy.paneCount in 1..3, "$name produced ${strategy.paneCount} panes")
        }
    }
}
