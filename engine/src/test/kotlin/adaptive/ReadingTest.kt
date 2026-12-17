package adaptive

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReadingTest {

    @Test
    fun `a wide pane is capped at a comfortable measure`() {
        val wide = Reading.contentWidthDp(1400)
        assertTrue(wide < 1400)
        assertTrue(Reading.measureChars(wide + 32) <= Reading.MAX_MEASURE_CHARS + 1)
    }

    @Test
    fun `a narrow pane uses all the width it has`() {
        assertEquals(368, Reading.contentWidthDp(400))
    }

    @Test
    fun `large text means fewer characters per line`() {
        assertTrue(Reading.measureChars(600, fontScale = 1.5f) < Reading.measureChars(600))
    }

    @Test
    fun `a 240dp pane is too narrow for comfortable body text`() {
        assertFalse(Reading.isComfortable(PaneLimits.MIN_PANE_DP))
        assertTrue(Reading.isComfortable(PaneLimits.MIN_READING_DP + 120))
    }

    @Test
    fun `every detail pane the engine produces is comfortable to read`() {
        Devices.all.forEach { (name, metrics) ->
            layoutPanes(metrics)
                .filter { it.role == PaneRole.Detail || it.role == PaneRole.Primary }
                .forEach { pane ->
                    val chars = Reading.measureChars(
                        Reading.contentWidthDp(pane.sizeDp, 32, 16, metrics.fontScale) + 32,
                        32, 16, metrics.fontScale,
                    )
                    assertTrue(chars >= 30, "$name: ${pane.role} gives $chars characters per line")
                }
        }
    }

    @Test
    fun `touch needs a bigger hit target than a pointer`() {
        assertEquals(48, minimumTouchTargetDp(InputMode.Touch))
        assertTrue(minimumTouchTargetDp(InputMode.Pointer) < minimumTouchTargetDp(InputMode.Touch))
    }

    @Test
    fun `a very wide pane gets a symmetric inset`() {
        assertTrue(contentInsetDp(1400) > 0)
        assertEquals(0, contentInsetDp(300))
    }

    @Test
    fun `describe produces one clean line per window`() {
        Devices.all.forEach { (name, metrics) ->
            val line = describe(name, metrics)
            assertTrue(line.startsWith(name))
            assertFalse(line.contains("PROBLEMS"), line)
        }
    }
}
