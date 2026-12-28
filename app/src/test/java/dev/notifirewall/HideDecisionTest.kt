package dev.notifirewall

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HideDecisionTest {
    private val blocked = ShadeItem("blocked", "g", isSummary = false, matchesRule = true)
    private val other = ShadeItem("other", "g", isSummary = false, matchesRule = false)
    private val summary = ShadeItem("summary", "g", isSummary = true, matchesRule = false)

    @Test fun hidesSummaryLeftWithoutVisibleChildren() {
        assertEquals(setOf("blocked", "summary"), notificationsToHide(listOf(blocked, summary), emptyList()))
        assertEquals(setOf("blocked", "summary"), notificationsToHide(listOf(summary), listOf(blocked)))
    }

    @Test fun keepsSummaryWhileAnotherChildIsVisible() =
        assertEquals(setOf("blocked"), notificationsToHide(listOf(blocked, other, summary), emptyList()))

    @Test fun ignoresUnrelatedNotifications() =
        assertEquals(emptySet<String>(), notificationsToHide(listOf(other, summary), emptyList()))

    @Test fun ruleMatchesOnlyTheSameKeyAndChannel() {
        val rule = UserRule("0|app|7|null|1", "voicemail", "App", "New voicemail")
        assertTrue(rule.matches("0|app|7|null|1", "voicemail"))
        assertFalse(rule.matches("0|app|8|null|1", "voicemail"))
        assertFalse(rule.matches("0|app|7|null|1", "missed_calls"))
    }
}
