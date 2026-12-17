package adaptive

/** Prints the decision table for every window in the catalogue. Used by CI as a smoke report. */
fun main() {
    val header = buildString {
        append("window".padEnd(24))
        append("size".padEnd(10))
        append("posture".padEnd(11))
        append("layout".padEnd(22))
        append("navigation".padEnd(17))
        append("panes (dp)".padEnd(38))
        append("chars/line")
    }
    println(header)
    println("-".repeat(header.length + 6))
    var problems = 0
    Devices.all.forEach { (name, metrics) ->
        val line = describe(name, metrics)
        if (line.contains("PROBLEMS")) problems++
        println(line)
    }
    println()
    println("${Devices.all.size} windows, $problems with layout problems")
    if (problems > 0) kotlin.system.exitProcess(1)
}
