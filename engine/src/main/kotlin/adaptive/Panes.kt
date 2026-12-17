package adaptive

/** A pane's position and size in dp, measured from the left or top edge of the window. */
data class Pane(val role: PaneRole, val startDp: Int, val sizeDp: Int) {
    val endDp: Int get() = startDp + sizeDp

    init {
        require(sizeDp > 0) { "$role would be ${sizeDp}dp wide" }
    }
}

enum class PaneRole { List, Detail, Supporting, Primary, Secondary }

/** Minimum usable widths. Below these a pane is a decoration, not a pane. */
object PaneLimits {
    const val MIN_PANE_DP = 240
    const val MIN_READING_DP = 320
    const val MAX_READING_DP = 720
}

/**
 * Allocates panes across the window for a strategy, leaving the hinge region empty.
 *
 * An occluding hinge is not a styling detail: content placed under it is physically invisible,
 * so the gap is removed from the layout before the panes are measured, not painted over
 * afterwards.
 */
fun layoutPanes(metrics: WindowMetrics, strategy: LayoutStrategy = chooseLayout(metrics)): List<Pane> {
    val fold = metrics.fold
    return when (strategy) {
        LayoutStrategy.SinglePane ->
            listOf(Pane(PaneRole.Primary, 0, metrics.widthDp))

        LayoutStrategy.BookTwoPage -> {
            requireNotNull(fold) { "book posture without a fold" }
            val left = fold.positionDp
            val right = metrics.widthDp - fold.positionDp - fold.sizeDp
            listOf(
                Pane(PaneRole.Primary, 0, left),
                Pane(PaneRole.Secondary, fold.positionDp + fold.sizeDp, right),
            )
        }

        LayoutStrategy.TableTopSplit -> {
            requireNotNull(fold) { "table-top posture without a fold" }
            val top = fold.positionDp
            val bottom = metrics.heightDp - fold.positionDp - fold.sizeDp
            listOf(
                Pane(PaneRole.Primary, 0, top),
                Pane(PaneRole.Secondary, fold.positionDp + fold.sizeDp, bottom),
            )
        }

        is LayoutStrategy.ListDetail -> {
            val gap = verticalHingeGap(metrics)
            val usable = metrics.widthDp - gap.size
            var list = (usable * strategy.listWeight).toInt().coerceAtLeast(PaneLimits.MIN_PANE_DP)
            if (usable - list < PaneLimits.MIN_READING_DP) list = usable - PaneLimits.MIN_READING_DP
            require(list >= PaneLimits.MIN_PANE_DP) {
                "a ${metrics.widthDp}dp window cannot hold two panes"
            }
            place(
                listOf(PaneRole.List, PaneRole.Detail),
                intArrayOf(list, usable - list),
                intArrayOf(PaneLimits.MIN_PANE_DP, PaneLimits.MIN_READING_DP),
                gap,
            )
        }

        is LayoutStrategy.ListDetailSupporting -> {
            val gap = verticalHingeGap(metrics)
            val usable = metrics.widthDp - gap.size
            val list = (usable * strategy.listWeight).toInt().coerceAtLeast(PaneLimits.MIN_PANE_DP)
            val supporting = (usable * strategy.supportingWeight).toInt()
                .coerceAtLeast(PaneLimits.MIN_PANE_DP)
            val detail = usable - list - supporting
            require(detail >= PaneLimits.MIN_READING_DP) {
                "a ${metrics.widthDp}dp window cannot hold three panes"
            }
            place(
                listOf(PaneRole.List, PaneRole.Detail, PaneRole.Supporting),
                intArrayOf(list, detail, supporting),
                intArrayOf(
                    PaneLimits.MIN_PANE_DP,
                    PaneLimits.MIN_READING_DP,
                    PaneLimits.MIN_PANE_DP,
                ),
                gap,
            )
        }
    }
}

/**
 * Places panes left to right, moving the seam between two of them onto the hinge.
 *
 * Weights decide how much space each pane gets; the hinge decides where the boundary falls. The
 * seam nearest the hinge is pulled onto it, and the hinge gap is then spent at that seam rather
 * than painted over. Only a seam whose neighbours both stay above their minimum width is moved —
 * when none can be, the hinge is unavoidable, the space is given to the last pane so the window
 * is still filled exactly, and [validate] reports the pane that ends up under it. A layout that
 * silently loses a column of text under a physical hinge is worse than one that says so.
 */
private fun place(roles: List<PaneRole>, sizes: IntArray, minimums: IntArray, gap: HingeGap): List<Pane> {
    val hinge = gap.position
    var snapped = false
    if (hinge != null && sizes.size > 1) {
        val seams = IntArray(sizes.size - 1)
        var running = 0
        for (i in 0 until sizes.size - 1) {
            running += sizes[i]
            seams[i] = running
        }
        val nearest = seams.indices.minByOrNull { kotlin.math.abs(seams[it] - hinge) }!!
        val shift = hinge - seams[nearest]
        if (sizes[nearest] + shift >= minimums[nearest] &&
            sizes[nearest + 1] - shift >= minimums[nearest + 1]
        ) {
            sizes[nearest] += shift
            sizes[nearest + 1] -= shift
            snapped = true
        }
    }
    if (!snapped) sizes[sizes.size - 1] += gap.size
    val panes = mutableListOf<Pane>()
    var cursor = 0
    for (i in sizes.indices) {
        panes += Pane(roles[i], cursor, sizes[i])
        cursor += sizes[i]
        if (snapped && cursor == hinge) cursor += gap.size
    }
    return panes
}

private class HingeGap(val position: Int?, val size: Int)

private fun verticalHingeGap(metrics: WindowMetrics): HingeGap {
    val fold = metrics.fold
    return if (fold != null && fold.orientation == FoldOrientation.Vertical && fold.occludes) {
        HingeGap(fold.positionDp, fold.sizeDp)
    } else {
        HingeGap(null, 0)
    }
}

/** Panes must not overlap, must stay inside the window, and must not sit under a hinge. */
fun validate(metrics: WindowMetrics, panes: List<Pane>): List<String> {
    val problems = mutableListOf<String>()
    val vertical = panes.firstOrNull()?.role != PaneRole.Primary ||
        Posture.of(metrics) != Posture.TableTop
    val limit = if (vertical) metrics.widthDp else metrics.heightDp
    panes.forEach {
        if (it.startDp < 0 || it.endDp > limit) {
            problems += "${it.role} spans ${it.startDp}..${it.endDp} outside a ${limit}dp window"
        }
        if (it.sizeDp < PaneLimits.MIN_PANE_DP && panes.size > 1) {
            problems += "${it.role} is ${it.sizeDp}dp, below the ${PaneLimits.MIN_PANE_DP}dp minimum"
        }
    }
    panes.zipWithNext().forEach { (a, b) ->
        if (b.startDp < a.endDp) problems += "${a.role} and ${b.role} overlap"
    }
    val fold = metrics.fold
    if (fold != null && fold.occludes) {
        val hinge = fold.positionDp until (fold.positionDp + fold.sizeDp)
        panes.forEach {
            if (it.startDp < hinge.last + 1 && it.endDp > hinge.first) {
                problems += "${it.role} is drawn under the hinge at ${fold.positionDp}dp"
            }
        }
    }
    return problems
}
