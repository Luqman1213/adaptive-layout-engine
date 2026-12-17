package adaptive

/**
 * The layout the app should show. One sealed type, decided in one place.
 *
 * The alternative — each screen deciding for itself from a width check — is how an app ends up
 * with a list that goes two-pane at 600dp and a reader that goes two-pane at 640dp, and nobody
 * can say which is right.
 */
sealed interface LayoutStrategy {
    val paneCount: Int

    /** Everything in one pane, navigating between destinations. */
    data object SinglePane : LayoutStrategy {
        override val paneCount = 1
    }

    /** List beside detail: the standard two-pane layout on a medium or expanded width. */
    data class ListDetail(val listWeight: Float = 0.38f) : LayoutStrategy {
        override val paneCount = 2

        init {
            require(listWeight in 0.2f..0.5f) { "list pane must be between 20% and 50%" }
        }
    }

    /** List, detail and a supporting pane, for an expanded width with room to spare. */
    data class ListDetailSupporting(
        val listWeight: Float = 0.26f,
        val supportingWeight: Float = 0.26f,
    ) : LayoutStrategy {
        override val paneCount = 3

        init {
            require(listWeight + supportingWeight <= 0.6f) { "detail pane would be too narrow" }
        }
    }

    /** Two pages either side of a vertical hinge, each a full pane. */
    data object BookTwoPage : LayoutStrategy {
        override val paneCount = 2
    }

    /** Content above a horizontal hinge, controls below. The laptop posture. */
    data object TableTopSplit : LayoutStrategy {
        override val paneCount = 2
    }
}

/** Where navigation lives, which follows width rather than device type. */
enum class NavigationType { BottomBar, NavigationRail, PermanentDrawer }

/**
 * Chooses the layout for a window.
 *
 * Order matters and is the whole design:
 *  1. A half-open hinge wins over width. The user has physically shaped the device; honouring
 *     the crease is the point of the posture.
 *  2. Large text wins over extra panes. Two columns of eight words each is worse than one
 *     readable column, and accessibility settings are not a corner case.
 *  3. A short window drops to one pane however wide it is. A 1000x320 freeform window and a
 *     891x411 phone in landscape are both wide enough for two panes and far too short to use
 *     them: two panes of four visible lines each is not a layout.
 *  4. Otherwise width decides, with the third pane only when the detail pane stays usable.
 */
fun chooseLayout(metrics: WindowMetrics): LayoutStrategy {
    when (Posture.of(metrics)) {
        Posture.Book -> if (metrics.widthDp >= SizeClass.MEDIUM_WIDTH_DP) return LayoutStrategy.BookTwoPage
        Posture.TableTop -> return LayoutStrategy.TableTopSplit
        else -> Unit
    }
    if (metrics.largeTextMode) return LayoutStrategy.SinglePane
    if (metrics.heightClass == SizeClass.Compact && metrics.orientation == Orientation.Landscape) {
        return LayoutStrategy.SinglePane
    }
    return when (metrics.widthClass) {
        SizeClass.Compact -> LayoutStrategy.SinglePane
        SizeClass.Medium -> LayoutStrategy.ListDetail()
        SizeClass.Expanded ->
            if (metrics.widthDp >= 1200 && !metrics.inMultiWindow) LayoutStrategy.ListDetailSupporting()
            else LayoutStrategy.ListDetail()
    }
}

fun chooseNavigation(metrics: WindowMetrics): NavigationType = when {
    metrics.widthClass == SizeClass.Compact -> NavigationType.BottomBar
    metrics.widthDp >= 1200 && !metrics.inMultiWindow -> NavigationType.PermanentDrawer
    else -> NavigationType.NavigationRail
}
