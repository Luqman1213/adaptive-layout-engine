package adaptive

/** A hinge or crease reported by the platform. */
data class FoldingFeature(
    val orientation: FoldOrientation,
    /** Distance from the left edge (vertical fold) or the top edge (horizontal fold). */
    val positionDp: Int,
    /** Width of the hinge itself. Zero on a seamless crease, non-zero on a physical gap. */
    val sizeDp: Int,
    val state: FoldState,
) {
    init {
        require(positionDp > 0) { "fold position must be positive" }
        require(sizeDp >= 0) { "fold size cannot be negative" }
    }

    /** A hinge with a physical gap hides content placed under it. */
    val occludes: Boolean get() = sizeDp > 0

    val isSeparating: Boolean get() = state == FoldState.HalfOpen || occludes
}

enum class FoldOrientation { Vertical, Horizontal }

enum class FoldState { Flat, HalfOpen }

/**
 * The posture a device is actually in. Derived, never asked for directly, because the same
 * hinge means different things depending on how the device is held.
 */
enum class Posture {
    /** No fold, or a flat fold that can be ignored. */
    Normal,

    /** Half-open with a vertical hinge: two pages side by side, like a book. */
    Book,

    /** Half-open with a horizontal hinge: screen on the table, content above the crease. */
    TableTop,

    /** Flat but with an occluding hinge: content must avoid the hinge region. */
    Separating;

    companion object {
        fun of(metrics: WindowMetrics): Posture {
            val fold = metrics.fold ?: return Normal
            return when {
                fold.state == FoldState.HalfOpen && fold.orientation == FoldOrientation.Vertical -> Book
                fold.state == FoldState.HalfOpen && fold.orientation == FoldOrientation.Horizontal -> TableTop
                fold.occludes -> Separating
                else -> Normal
            }
        }
    }
}
