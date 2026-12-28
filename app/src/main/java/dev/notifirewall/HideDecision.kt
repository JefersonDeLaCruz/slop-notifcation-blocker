package dev.notifirewall

/** The parts of a notification needed to decide whether it should be hidden. */
data class ShadeItem(
    val key: String,
    val groupKey: String,
    val isSummary: Boolean,
    val matchesRule: Boolean,
)

/**
 * Returns the keys to hide: everything matching a rule, plus group summaries whose only
 * remaining children are hidden. Without that, an empty summary would still show and alert.
 */
fun notificationsToHide(active: List<ShadeItem>, snoozed: List<ShadeItem>): Set<String> {
    val all = active + snoozed
    val hiddenGroups = all.filter { it.matchesRule }.map { it.groupKey }.toSet()
    val visibleGroups =
        active.filter { !it.isSummary && !it.matchesRule }.map { it.groupKey }.toSet()
    return all.filter {
        it.matchesRule ||
            (it.isSummary && it.groupKey in hiddenGroups && it.groupKey !in visibleGroups)
    }.map { it.key }.toSet()
}
