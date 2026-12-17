package demo

import adaptive.Devices
import adaptive.LayoutStrategy
import adaptive.Pane
import adaptive.PaneRole
import adaptive.Posture
import adaptive.Reading
import adaptive.WindowMetrics
import adaptive.chooseLayout
import adaptive.chooseNavigation
import adaptive.layoutPanes
import adaptive.minimumTouchTargetDp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

/**
 * A desktop harness that renders the engine's decision for any window in the catalogue.
 *
 * Nothing in this file decides anything. It asks the engine what the layout is and draws it,
 * which is the contract an Android, iOS or desktop target would use unchanged.
 */

private fun paneColour(role: PaneRole): Color = when (role) {
    PaneRole.List -> Color(0xFF2F6F4F)
    PaneRole.Detail -> Color(0xFF2B5C8A)
    PaneRole.Supporting -> Color(0xFF6B4A86)
    PaneRole.Primary -> Color(0xFF2B5C8A)
    PaneRole.Secondary -> Color(0xFF8A5200)
}

@Composable
private fun PaneLabel(pane: Pane) {
    Column(Modifier.padding(10.dp)) {
        Text(pane.role.name, color = Color.White, style = MaterialTheme.typography.labelLarge)
        Text("${pane.sizeDp} dp", color = Color.White, style = MaterialTheme.typography.bodySmall)
        Text("${Reading.measureChars(pane.sizeDp)} chars per line", color = Color.White,
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun PanePreview(metrics: WindowMetrics, modifier: Modifier = Modifier) {
    val strategy = chooseLayout(metrics)
    val panes = layoutPanes(metrics, strategy)
    val vertical = strategy == LayoutStrategy.TableTopSplit
    val total = (if (vertical) metrics.heightDp else metrics.widthDp).toFloat()

    Box(modifier.background(Color(0xFFEDEFF2))) {
        if (vertical) {
            Column(Modifier.fillMaxSize()) {
                var cursor = 0
                for (pane in panes) {
                    if (pane.startDp > cursor) {
                        Spacer(Modifier.fillMaxWidth().weight((pane.startDp - cursor) / total))
                    }
                    Box(
                        Modifier.fillMaxWidth().weight(pane.sizeDp / total).padding(3.dp)
                            .background(paneColour(pane.role)),
                    ) { PaneLabel(pane) }
                    cursor = pane.endDp
                }
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                var cursor = 0
                for (pane in panes) {
                    if (pane.startDp > cursor) {
                        Spacer(Modifier.fillMaxHeight().weight((pane.startDp - cursor) / total))
                    }
                    Box(
                        Modifier.fillMaxHeight().weight(pane.sizeDp / total).padding(3.dp)
                            .background(paneColour(pane.role)),
                    ) { PaneLabel(pane) }
                    cursor = pane.endDp
                }
            }
        }
    }
}

@Composable
fun DemoApp() {
    var selected by remember { mutableStateOf(Devices.all.keys.first()) }
    val metrics = Devices.all.getValue(selected)
    val strategy = chooseLayout(metrics)

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Adaptive layout engine", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Pick a window. The engine decides the layout; this screen only draws the result.",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Column(Modifier.height(150.dp).verticalScroll(rememberScrollState())) {
            for (row in Devices.all.keys.chunked(4)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (name in row) {
                        FilterChip(
                            selected = name == selected,
                            onClick = { selected = name },
                            label = { Text(name) },
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "${metrics.widthDp} x ${metrics.heightDp} dp, ${metrics.widthClass} width, "
                + "${Posture.of(metrics)} posture",
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "layout ${strategy::class.simpleName}, navigation ${chooseNavigation(metrics)}, "
                + "minimum touch target ${minimumTouchTargetDp(metrics.input)} dp",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            PanePreview(metrics, Modifier.fillMaxSize())
        }
    }
}

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Adaptive layout engine") {
        MaterialTheme { DemoApp() }
    }
}
