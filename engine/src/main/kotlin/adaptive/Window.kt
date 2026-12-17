package adaptive

/**
 * What the app actually knows about the space it has been given.
 *
 * Deliberately not "device type". A phone in desktop mode, a tablet in split screen and a
 * foldable half-open are all just a width, a height, a density and possibly a hinge, and code
 * that branches on `isTablet` gets every one of those wrong.
 */
data class WindowMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val fold: FoldingFeature? = null,
    val input: InputMode = InputMode.Touch,
    val fontScale: Float = 1.0f,
    val inMultiWindow: Boolean = false,
) {
    init {
        require(widthDp > 0 && heightDp > 0) { "window must have a positive size" }
        require(fontScale > 0f) { "font scale must be positive" }
        fold?.let {
            require(it.orientation == FoldOrientation.Vertical || it.positionDp < heightDp) {
                "horizontal fold at ${it.positionDp}dp lies outside a ${heightDp}dp window"
            }
            require(it.orientation == FoldOrientation.Horizontal || it.positionDp < widthDp) {
                "vertical fold at ${it.positionDp}dp lies outside a ${widthDp}dp window"
            }
        }
    }

    val orientation: Orientation
        get() = if (widthDp >= heightDp) Orientation.Landscape else Orientation.Portrait

    val widthClass: SizeClass get() = SizeClass.ofWidth(widthDp)
    val heightClass: SizeClass get() = SizeClass.ofHeight(heightDp)

    /** Font scale above this makes multi-pane layouts unreadable before they are useful. */
    val largeTextMode: Boolean get() = fontScale >= 1.3f
}

enum class Orientation { Portrait, Landscape }

/**
 * Material 3 window size classes. Breakpoints are the published ones; they are here as named
 * constants rather than magic numbers so a test can state what each boundary means.
 */
enum class SizeClass {
    Compact, Medium, Expanded;

    companion object {
        const val MEDIUM_WIDTH_DP = 600
        const val EXPANDED_WIDTH_DP = 840
        const val MEDIUM_HEIGHT_DP = 480
        const val EXPANDED_HEIGHT_DP = 900

        fun ofWidth(dp: Int): SizeClass = when {
            dp < MEDIUM_WIDTH_DP -> Compact
            dp < EXPANDED_WIDTH_DP -> Medium
            else -> Expanded
        }

        fun ofHeight(dp: Int): SizeClass = when {
            dp < MEDIUM_HEIGHT_DP -> Compact
            dp < EXPANDED_HEIGHT_DP -> Medium
            else -> Expanded
        }
    }
}

/** How the user is driving the app right now, which changes hit targets and affordances. */
enum class InputMode { Touch, Pointer, Keyboard }
