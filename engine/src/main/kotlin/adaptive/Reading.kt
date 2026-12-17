package adaptive

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Text measure and touch targets.
 *
 * A pane that is allowed to grow without limit produces 180-character lines, which are harder
 * to read than the phone layout the tablet was supposed to improve on. Typographic practice
 * puts a comfortable measure at roughly 45 to 75 characters, so the content column is capped
 * and centred rather than stretched.
 */
object Reading {
    const val MIN_MEASURE_CHARS = 45
    const val MAX_MEASURE_CHARS = 75

    /** Rough advance width of one character at a given body size and font scale. */
    fun charWidthDp(bodySizeSp: Int = 16, fontScale: Float = 1f): Double =
        bodySizeSp * fontScale * 0.5

    fun measureChars(paneWidthDp: Int, horizontalPaddingDp: Int = 32,
                     bodySizeSp: Int = 16, fontScale: Float = 1f): Int {
        val content = max(0, paneWidthDp - horizontalPaddingDp)
        return (content / charWidthDp(bodySizeSp, fontScale)).toInt()
    }

    /** The content width to use inside a pane, capped at a comfortable measure. */
    fun contentWidthDp(paneWidthDp: Int, horizontalPaddingDp: Int = 32,
                       bodySizeSp: Int = 16, fontScale: Float = 1f): Int {
        val available = max(0, paneWidthDp - horizontalPaddingDp)
        val cap = (MAX_MEASURE_CHARS * charWidthDp(bodySizeSp, fontScale)).roundToInt()
        return min(available, cap)
    }

    fun isComfortable(paneWidthDp: Int, horizontalPaddingDp: Int = 32,
                      bodySizeSp: Int = 16, fontScale: Float = 1f): Boolean =
        measureChars(paneWidthDp, horizontalPaddingDp, bodySizeSp, fontScale) >= MIN_MEASURE_CHARS
}

/**
 * Minimum hit target. Touch needs a finger-sized target; a mouse does not, and forcing 48dp
 * everywhere wastes a desktop window. Both are platform minimums, not preferences.
 */
fun minimumTouchTargetDp(input: InputMode): Int = when (input) {
    InputMode.Touch -> 48
    InputMode.Pointer -> 32
    InputMode.Keyboard -> 32
}

/** Window inset for the content column so a wide pane does not stretch the text. */
fun contentInsetDp(paneWidthDp: Int, fontScale: Float = 1f): Int =
    max(0, (paneWidthDp - Reading.contentWidthDp(paneWidthDp, 0, 16, fontScale)) / 2)
