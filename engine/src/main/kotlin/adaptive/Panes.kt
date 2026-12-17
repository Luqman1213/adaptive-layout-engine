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
            val detailStart = list + gap.sizeAfter(list)
            listOf(
                Pane(PaneRole.List, 0, list),
                Pane(PaneRole.Detail, detailStart, metrics.widthDp - detailStart),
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
            val detailStart = list + gap.sizeAfter(list)
            val supportingStart = detailStart + detail + gap.sizeAfter(detailStart + detail)
            listOf(
                Pane(PaneRole.List, 0, list),
                Pane(PaneRole.Detail, detailStart, detail),
                Pane(PaneRole.Supporting, supportingStart, supporting),
            )
        }
    }
}

private class HingeGap(val position: Int?, val size: Int) {
    /** The hinge only costs space at the boundary it actually falls on. */
    fun sizeAfter(boundary: Int): Int =
        if (position != null && boundary in (position - 48)..(position + 48)) size else 0
}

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
