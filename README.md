# adaptive-layout — one place that decides how a screen folds, splits and resizes

A Kotlin engine that turns the window an app has actually been given — width, height, hinge,
input, font scale, multi-window — into a layout decision, plus a Compose Multiplatform desktop
harness that draws the result.

The engine knows nothing about devices. A phone in desktop mode, a tablet in split screen and
a foldable half-open are all just a width, a height and possibly a crease, and code that
branches on `isTablet` gets every one of those wrong.

```bash
gradle :engine:test        # 38 tests
gradle :engine:run         # the decision table for 17 window configurations
gradle :demo:run           # the Compose Multiplatform desktop harness
```

## The decision table

```
window                  size      posture    layout                navigation       panes (dp)
---------------------------------------------------------------------------------------------
phone portrait          411x891   Normal     SinglePane            BottomBar        Primary:411
foldable book posture   840x882   Book       BookTwoPage           NavigationRail   Primary:420 | Secondary:420
foldable table-top      882x840   TableTop   TableTopSplit         PermanentDrawer  Primary:420 | Secondary:420
foldable with hinge gap 900x882   Separating ListDetail            NavigationRail   List:332 | Detail:436
tablet landscape        1194x834  Normal     ListDetail            NavigationRail   List:453 | Detail:741
tablet split 50%        597x834   Normal     SinglePane            BottomBar        Primary:597
freeform, very short    1000x320  Normal     SinglePane            NavigationRail   Primary:1000
desktop                 1512x982  Normal     ListDetailSupporting  PermanentDrawer  List:393 | Detail:726 | Supporting:393
tablet, large text      1194x834  Normal     SinglePane            PermanentDrawer  Primary:1194
```

## The rules, and why they are in that order

1. **A half-open hinge beats width.** The user has physically shaped the device; honouring the
   crease is the whole point of the posture. A table-top foldable splits above and below the
   fold even though it is 882dp wide and would otherwise get a two-pane layout.
2. **Large text beats extra panes.** At a 1.5 font scale, two columns of eight words each are
   worse than one readable column. Accessibility settings are not a corner case, and a tablet
   at large text drops to a single pane.
3. **A short window drops to one pane even when it is wide.** A 1000x320 freeform window passes
   every width check and is useless split in two.
4. **Then width decides** — and the third pane appears only when the detail pane stays readable
   and the app is not in multi-window.

## What the engine actually handles

**Hinges are layout, not decoration.** A hinge with a physical gap hides whatever is drawn
under it, so the gap is removed from the layout *before* the panes are measured. `validate()`
reports any pane that spans the hinge region, and a test sweeps every catalogue window to prove
none does.

**Panes have a minimum, and it is a build error below it.** 240dp for any pane, 320dp for one
holding body text. Asking for a two-pane layout in a 400dp window throws with the reason
instead of silently producing a 60dp list that renders as a grey stripe.

**Text measure is capped.** A pane allowed to grow without limit produces 180-character lines,
which read worse than the phone layout the tablet was meant to improve on. Content is capped at
roughly 75 characters and the rest becomes inset. A test asserts every pane the engine produces
gives at least 30 characters per line, across all 17 windows.

**Input changes hit targets, not layout.** 48dp for touch, 32dp for a pointer — both platform
minimums, and forcing the touch figure on a desktop window wastes it.

**Navigation follows width**: bottom bar, navigation rail, permanent drawer. Split-screen is
judged by its own width, so a slide-over panel on a tablet gets the bottom bar a phone gets.

## Tests

38 tests, and the ones worth reading are the sweeps rather than the examples:

* every width from 320 to 1600 in steps of 11, at three heights, must produce panes that fit
  the window, do not overlap, stay above the minimum and avoid the hinge;
* every detail pane the engine produces, across the whole catalogue, must give a readable line
  length at the window's own font scale;
* a two-pane layout in a window too small for one must throw rather than return.

A layout engine is exactly the kind of code where a sweep finds what examples miss: the bug is
never at 600dp, it is at 611dp where the list rounds down and the detail pane loses four pixels.

## Repository

```
engine/      pure Kotlin, no UI framework
  Window.kt    window metrics, Material 3 size classes, input mode, font scale
  Fold.kt      hinge features and the postures derived from them
  Layout.kt    the layout strategy and navigation decisions
  Panes.kt     pane allocation around the hinge, and validation
  Reading.kt   text measure, content width, touch targets
  Devices.kt   17 named window configurations used by tests and the demo
  Main.kt      prints the decision table
demo/        Compose Multiplatform desktop harness that renders the engine's output
docs/        the decision rules, and notes on testing layout code
```

Kotlin 2.1, Compose Multiplatform 1.7.3, JVM 17. CI runs the engine tests, prints the decision
table into the run summary and compiles the Compose module on every push.

## Scope

The engine is complete and tested; the Compose module is a desktop harness, not a shipped app.
There are no Android or iOS targets here — adding them is a source-set and a platform
`WindowMetrics` provider, since the engine has no framework dependency, but it is not done and
I would not claim otherwise. I have not shipped a production mobile app; this is the layout
problem from that work isolated into something I could build and test properly.
