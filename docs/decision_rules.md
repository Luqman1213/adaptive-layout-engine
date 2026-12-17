# The decision rules

`chooseLayout(metrics)` is the only place in the codebase that decides how many panes a screen
has. Every rule below is a test.

## Order of evaluation

| # | Rule | Why it comes first |
|---|---|---|
| 1 | Half-open hinge, vertical -> two pages; horizontal -> split above and below | The user physically shaped the device. A table-top foldable is 882dp wide and would otherwise get a side-by-side layout the posture makes useless. |
| 2 | Font scale at or above 1.3 -> single pane | Two columns of eight words are worse than one readable column. |
| 3 | Compact height in landscape below 840dp wide -> single pane | A 1000x320 freeform window passes every width check and cannot usefully hold two panes. |
| 4 | Width class decides; the third pane only at 1200dp and not in multi-window | A supporting pane in a split-screen window leaves a detail pane nobody can read. |

## Breakpoints

Material 3 width classes: compact below 600dp, medium below 840dp, expanded above. Height
classes: compact below 480dp, medium below 900dp. They are named constants in `SizeClass` so
a test can state what each boundary means rather than repeating the number.

## Minimum sizes

| Limit | Value | Meaning |
|---|---|---|
| `MIN_PANE_DP` | 240 | below this a pane is a stripe, not a pane |
| `MIN_READING_DP` | 320 | the floor for a pane holding body text |
| `MAX_READING_DP` | 720 | beyond this, content is inset rather than stretched |

Asking for a layout that cannot meet these throws with the window size in the message. A silent
zero-width pane is worse than a crash, because it reaches a user.

## Hinges

A hinge with `sizeDp > 0` physically hides what is drawn under it. The gap is subtracted from
the usable width before panes are measured, and the pane boundary is snapped to the hinge
position when it falls within 48dp of it. `validate()` returns a list of problems rather than
throwing, so a caller can log them in a debug build and a test can assert the list is empty for
every window in the catalogue.

A flat hinge with no gap is ignored: there is nothing to avoid, and treating it as separating
would split a perfectly usable flat screen in two.
