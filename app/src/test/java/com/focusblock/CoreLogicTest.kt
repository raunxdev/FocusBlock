package com.focusblock

import com.focusblock.data.BlockReason
import com.focusblock.data.BlockState
import com.focusblock.data.BlockStore
import com.focusblock.data.FilterRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class CoreLogicTest {

    @Test
    fun normalizeDomain_stripsProtocolWwwPathAndPort() {
        assertEquals("example.com", BlockStore.normalizeDomain("https://www.Example.com/some/path?a=1#frag"))
        assertEquals("sub.domain.org", BlockStore.normalizeDomain("http://sub.domain.org:8080/login"))
        assertEquals("reddit.com", BlockStore.normalizeDomain("  www.reddit.com  "))
    }

    @Test
    fun normalizeDomain_rejectsInvalidInputs() {
        assertNull(BlockStore.normalizeDomain(""))
        assertNull(BlockStore.normalizeDomain("   "))
        assertNull(BlockStore.normalizeDomain("localhost"))
        assertNull(BlockStore.normalizeDomain("not a domain.com"))
    }

    @Test
    fun filterRules_matchesExactSubdomainAndKeyword() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("reddit.com"),
            adDomains = setOf("doubleclick.net"),
            trackerDomains = setOf("analytics.example.org"),
            keywords = setOf("casino"),
        )

        assertTrue(rules.isBlocked("reddit.com"))
        assertTrue(rules.isBlocked("old.reddit.com"))
        assertTrue(rules.isAdBlocked("ad.doubleclick.net"))
        assertTrue(rules.isTrackerBlocked("analytics.example.org"))
        assertTrue(rules.isBlocked("best-casino-online.xyz"))
        assertFalse(rules.isBlocked("wikipedia.org"))

        val disabled = rules.copy(enabled = false)
        assertFalse(disabled.isBlocked("reddit.com"))
        assertFalse(disabled.isAdBlocked("doubleclick.net"))
        assertFalse(disabled.isTrackerBlocked("analytics.example.org"))
    }

    @Test
    fun filterRules_isBlockedUrlOrQuery_checksUrlsAndQueries() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("reddit.com"),
            keywords = setOf("gambling"),
        )

        assertTrue(rules.isBlockedUrlOrQuery("https://www.reddit.com/r/kotlin"))
        assertTrue(rules.isBlockedUrlOrQuery("online gambling tips"))
        assertFalse(rules.isBlockedUrlOrQuery("kotlin coroutines documentation"))
        assertFalse(rules.copy(enabled = false).isBlockedUrlOrQuery("https://reddit.com"))
    }

    @Test
    fun blockState_isPinActive_requiresHashAndEnabled() {
        assertFalse(BlockState(pinHash = null, pinEnabled = true).isPinActive)
        assertFalse(BlockState(pinHash = "salt:hash", pinEnabled = false).isPinActive)
        assertTrue(BlockState(pinHash = "salt:hash", pinEnabled = true).isPinActive)
    }

    @Test
    fun blockState_quotesForSelection_handlesCategoriesAndCustomQuotes() {
        val custom = listOf("Stay sharp.", "Keep building.")
        val myQuotes = BlockState.quotesForSelection(BlockState.QUOTE_CAT_CUSTOM, custom)
        assertEquals(listOf("Stay sharp." to "", "Keep building." to ""), myQuotes)

        val emptyCustomFallback = BlockState.quotesForSelection(BlockState.QUOTE_CAT_CUSTOM, emptyList())
        assertEquals(BlockState.MOTIVATIONAL_QUOTES, emptyCustomFallback)

        val stoicOnly = BlockState.quotesForSelection(BlockState.QUOTE_CAT_STOIC, custom)
        assertTrue(stoicOnly.isNotEmpty())
        assertFalse(stoicOnly.any { it.first == "Stay sharp." })

        val allWithCustom = BlockState.quotesForSelection(BlockState.QUOTE_CAT_ALL, custom)
        assertTrue(allWithCustom.any { it.first == "Stay sharp." })
    }

    @Test
    fun blockState_strictMode_checksExpiryAndFormatsRemaining() {
        val now = 1_000_000L
        assertFalse(BlockState(strictModeUntilMs = 0L).isStrictModeActive(now))
        assertFalse(BlockState(strictModeUntilMs = now).isStrictModeActive(now))

        val twoHoursTenMins = BlockState(strictModeUntilMs = now + (130L * 60_000L))
        assertTrue(twoHoursTenMins.isStrictModeActive(now))
        assertEquals("2h 10m left", twoHoursTenMins.strictModeRemainingLabel(now))

        val oneDayTwoHours = BlockState(strictModeUntilMs = now + (26L * 60L * 60_000L))
        assertEquals("1d 2h left", oneDayTwoHours.strictModeRemainingLabel(now))

        val lockoutActive = BlockState(
            strictModeUntilMs = now + 600_000L,
            strictLockoutUntilMs = now + 420_000L,
        )
        assertTrue(lockoutActive.isStrictLockoutActive(now))
        assertEquals(420, lockoutActive.strictLockoutRemainingSeconds(now))

        val lockoutWithoutStrict = BlockState(
            strictModeUntilMs = now - 1L,
            strictLockoutUntilMs = now + 420_000L,
        )
        assertFalse(lockoutWithoutStrict.isStrictLockoutActive(now))
        assertEquals(0, lockoutWithoutStrict.strictLockoutRemainingSeconds(now))
    }

    @Test
    fun filterRules_classifyUrlOrQuery_distinguishesAdultFromSocial() {
        val rules = FilterRules(
            enabled = true,
            domains = setOf("pornhub.com", "instagram.com", "news.ycombinator.com"),
            keywords = setOf("porn"),
            adultDomains = setOf("pornhub.com"),
            adultStems = setOf("porn"),
            socialDomains = setOf("instagram.com"),
        )
        assertEquals(BlockReason.ADULT, rules.classifyUrlOrQuery("https://www.pornhub.com"))
        assertEquals(BlockReason.ADULT, rules.classifyUrlOrQuery("free porn"))
        assertEquals(BlockReason.SOCIAL, rules.classifyUrlOrQuery("https://instagram.com/explore"))
        assertEquals(BlockReason.CUSTOM_SITE, rules.classifyUrlOrQuery("news.ycombinator.com"))
        assertEquals(BlockReason.NONE, rules.classifyUrlOrQuery("whatsapp.com"))
    }

    @Test
    fun filterRules_aggressiveAdHosts_blocksAdSubdomainsOnly() {
        val rules = FilterRules(
            enabled = true,
            domains = emptySet(),
            adDomains = FilterRules.POPUP_REDIRECT_DOMAINS,
            keywords = emptySet(),
            aggressiveAdHosts = true,
        )
        assertTrue(rules.isAdBlocked("popads.net"))
        assertTrue(rules.isAdBlocked("cdn.popads.net"))
        assertTrue(rules.isAdBlocked("ads.example.com"))
        assertTrue(rules.isAdBlocked("trk.somesite.org"))
        assertFalse(rules.isAdBlocked("adobe.com"))
        assertFalse(rules.isAdBlocked("wikipedia.org"))
    }

    @Test
    fun blockState_strictSchedule_handlesDaytimeAndOvernightWindows() {
        fun timeAt(hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val daytime = BlockState(
            strictScheduleEnabled = true,
            strictScheduleStartMin = 9 * 60,
            strictScheduleEndMin = 17 * 60,
        )
        assertTrue(daytime.isStrictModeActive(timeAt(10, 30)))
        assertFalse(daytime.isStrictModeActive(timeAt(17, 0)))
        assertFalse(daytime.isStrictModeActive(timeAt(8, 59)))

        val overnight = BlockState(
            strictScheduleEnabled = true,
            strictScheduleStartMin = 22 * 60,
            strictScheduleEndMin = 7 * 60,
        )
        assertTrue(overnight.isStrictModeActive(timeAt(23, 15)))
        assertTrue(overnight.isStrictModeActive(timeAt(6, 30)))
        assertFalse(overnight.isStrictModeActive(timeAt(7, 0)))
        assertFalse(overnight.isStrictModeActive(timeAt(14, 0)))

        assertEquals("9:00 AM", BlockState.formatMinutesOfDay(9 * 60))
        assertEquals("5:30 PM", BlockState.formatMinutesOfDay(17 * 60 + 30))
    }
}
