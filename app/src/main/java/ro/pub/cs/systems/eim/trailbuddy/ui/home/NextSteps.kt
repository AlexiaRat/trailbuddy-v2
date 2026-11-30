package ro.pub.cs.systems.eim.trailbuddy.ui.home

enum class NextStepKey { PERMISSIONS, WATCH, FIRST_HIKE }

data class NextStep(
    val key: NextStepKey,
    val title: String,
    val hint: String,
    val done: Boolean,
)

data class NextStepsInput(
    val locationGranted: Boolean,
    val notificationsGranted: Boolean,

    val watchSupported: Boolean,
    val watchPaired: Boolean,

    val hikeCount: Int?,
)

object NextSteps {
    const val ALL_DONE_KEY = "ALL_DONE"

    fun build(input: NextStepsInput): List<NextStep> = buildList {
        add(permissionsStep(input))
        if (input.watchSupported) {
            add(
                NextStep(
                    key = NextStepKey.WATCH,
                    title = "Conecteaza ceasul",
                    hint = "Distanta si timpul, direct pe incheietura",
                    done = input.watchPaired,
                ),
            )
        }
        input.hikeCount?.let { count ->
            add(
                NextStep(
                    key = NextStepKey.FIRST_HIKE,
                    title = "Fa primul traseu",
                    hint = "Apasa Porneste cand esti gata de plecare",
                    done = count > 0,
                ),
            )
        }
    }

    private fun permissionsStep(input: NextStepsInput): NextStep {
        val location = input.locationGranted
        val notifications = input.notificationsGranted
        val (title, hint) = when {
            !location && !notifications -> "Permite locatia si notificarile" to "Pentru traseu si vreme"
            !location -> "Permite locatia" to "Ca sa inregistrez traseul si sa-ti arat vremea"
            !notifications -> "Permite notificarile" to "Ca sa vezi inregistrarea in curs"
            else -> "Permite locatia si notificarile" to "Pentru traseu si vreme"
        }
        return NextStep(NextStepKey.PERMISSIONS, title, hint, done = location && notifications)
    }

    fun pending(steps: List<NextStep>): List<NextStep> = steps.filterNot { it.done }

    fun doneCount(steps: List<NextStep>): Int = steps.count { it.done }

    fun isVisible(steps: List<NextStep>, dismissed: Set<String>): Boolean {
        if (steps.isEmpty()) return false
        val pending = pending(steps)
        return if (pending.isEmpty()) ALL_DONE_KEY !in dismissed else pending.any { it.key.name !in dismissed }
    }

    fun keysToDismiss(steps: List<NextStep>): Set<String> {
        val pending = pending(steps)
        return if (pending.isEmpty()) setOf(ALL_DONE_KEY) else pending.map { it.key.name }.toSet()
    }

    fun suggestion(steps: List<NextStep>, dismissed: Set<String>): NextStep? =
        steps.firstOrNull { !it.done && it.key.name !in dismissed }
}
