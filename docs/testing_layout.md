# Testing layout code

Layout bugs do not live at the breakpoints you thought about. They live at 611dp, where the
list pane rounds down and the detail pane loses four pixels, or at the one window where the
hinge happens to fall two pixels from a pane boundary.

So the tests here are mostly sweeps, not examples:

```kotlin
@Test
fun `every pane stays above the minimum across a wide sweep of widths`() {
    for (width in 320..1600 step 11) {
        for (height in listOf(600, 900, 1200)) {
            val m = WindowMetrics(width, height)
            assertTrue(validate(m, layoutPanes(m)).isEmpty())
        }
    }
}
```

That one test covers 351 window sizes and asserts four properties at each: panes fit inside the
window, do not overlap, stay above the minimum, and avoid the hinge. The step of 11 is
deliberate — a step of 10 lands on round numbers, which are exactly the ones that already work.

Three more properties worth asserting rather than eyeballing:

* **Every detail pane is readable.** Across all 17 catalogue windows, at that window's own font
  scale, the content column must give at least 30 characters per line.
* **Impossible layouts throw.** `layoutPanes(WindowMetrics(400, 900), ListDetail())` must fail
  with the reason, not return a 60dp list.
* **The validator catches what the builder would not produce.** `validate()` is tested against
  hand-built bad input — overlapping panes, a pane across the hinge — so it is known to work
  when something else starts producing panes.

What is **not** tested here is pixel rendering. The engine returns numbers; the Compose module
draws them. Keeping the decision in plain Kotlin is what makes 38 fast tests possible instead
of a screenshot suite that needs a device farm.
