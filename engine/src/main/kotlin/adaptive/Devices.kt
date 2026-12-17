package adaptive

/**
 * Named window configurations used in tests and in the demo.
 *
 * These are windows, not products: the point of the engine is that nothing branches on which
 * device it is, and this list exists only so a test can say "the half-open book posture"
 * instead of repeating six numbers.
 */
object Devices {
    val phonePortrait = WindowMetrics(411, 891)
    val phoneLandscape = WindowMetrics(891, 411)

    val foldableClosed = WindowMetrics(384, 882)

    val foldableOpenFlat = WindowMetrics(
        widthDp = 840, heightDp = 882,
        fold = FoldingFeature(FoldOrientation.Vertical, 420, 0, FoldState.Flat),
    )

    val foldableBook = WindowMetrics(
        widthDp = 840, heightDp = 882,
        fold = FoldingFeature(FoldOrientation.Vertical, 420, 0, FoldState.HalfOpen),
    )

    val foldableTableTop = WindowMetrics(
        widthDp = 882, heightDp = 840,
        fold = FoldingFeature(FoldOrientation.Horizontal, 420, 0, FoldState.HalfOpen),
    )

    val foldableWithHinge = WindowMetrics(
        widthDp = 900, heightDp = 882,
        fold = FoldingFeature(FoldOrientation.Vertical, 440, 24, FoldState.Flat),
    )

    val tabletPortrait = WindowMetrics(834, 1194, input = InputMode.Touch)
    val tabletLandscape = WindowMetrics(1194, 834, input = InputMode.Touch)
    val tabletWithKeyboard = WindowMetrics(1194, 834, input = InputMode.Keyboard)

    // Half of a 1366dp tablet in landscape: a medium width in its own right.
    val tabletSplitHalf = WindowMetrics(683, 1024, inMultiWindow = true)
    val tabletSlideOver = WindowMetrics(375, 834, inMultiWindow = true)
    val freeformShort = WindowMetrics(1000, 320, inMultiWindow = true)

    val desktop = WindowMetrics(1512, 982, input = InputMode.Pointer)
    val desktopNarrow = WindowMetrics(760, 900, input = InputMode.Pointer)

    val phoneLargeText = WindowMetrics(411, 891, fontScale = 1.5f)
    val tabletLargeText = WindowMetrics(1194, 834, fontScale = 1.5f)

    val all: Map<String, WindowMetrics> = linkedMapOf(
        "phone portrait" to phonePortrait,
        "phone landscape" to phoneLandscape,
        "foldable closed" to foldableClosed,
        "foldable open, flat" to foldableOpenFlat,
        "foldable book posture" to foldableBook,
        "foldable table-top" to foldableTableTop,
        "foldable with hinge gap" to foldableWithHinge,
        "tablet portrait" to tabletPortrait,
        "tablet landscape" to tabletLandscape,
        "tablet with keyboard" to tabletWithKeyboard,
        "tablet split 50%" to tabletSplitHalf,
        "tablet slide over" to tabletSlideOver,
        "freeform, very short" to freeformShort,
        "desktop" to desktop,
        "desktop narrow" to desktopNarrow,
        "phone, large text" to phoneLargeText,
        "tablet, large text" to tabletLargeText,
    )
}

/** One line per window: what the engine decides and why. Used by the demo and the CI report. */
fun describe(name: String, metrics: WindowMetrics): String {
    val strategy = chooseLayout(metrics)
    val panes = layoutPanes(metrics, strategy)
    val problems = validate(metrics, panes)
    val sizes = panes.joinToString(" | ") { "${it.role}:${it.sizeDp}" }
    val measure = panes.filter { it.role != PaneRole.List }
        .joinToString(",") { Reading.measureChars(it.sizeDp, 32, 16, metrics.fontScale).toString() }
    return buildString {
        append(name.padEnd(24))
        append("${metrics.widthDp}x${metrics.heightDp}".padEnd(10))
        append(Posture.of(metrics).name.padEnd(11))
        append(strategy::class.simpleName!!.padEnd(22))
        append(chooseNavigation(metrics).name.padEnd(17))
        append(sizes.padEnd(38))
        append("measure ${measure}")
        if (problems.isNotEmpty()) append("  PROBLEMS: ${problems.joinToString("; ")}")
    }
}
