package com.voltyinstinct.grokbotwidget

import org.junit.Assert.*
import org.junit.Test

class FeedTest {
    companion object {
        val SAMPLE = """{"generated_at":"2026-12-08T10:30:00+02:00","unknown_key":[1,2],
          "team_status":[{"title":"Trader","state":"working","last_run":"2026-12-08T10:20:00+02:00"},
                         {"title":"Researcher","state":"waiting on you","last_run":"2026-12-08T09:00:00+02:00"},
                         {"title":"Ops","state":"stuck","last_run":"2026-12-07T23:00:00+02:00"}],
          "usage":[{"label":"Plan","pct":42},{"label":"Tokens","pct":91}],
          "questions":3,
          "by_team":[{"title":"Trader","count":2},{"title":"Ops","count":1}],
          "alerts":[{"severity":"high","line":"Disk almost full","team_member":"Ops"}]}"""
    }

    @Test fun parsesShape() {
        val d = Feed.parse(SAMPLE)
        assertEquals(3, d.bots.size)
        assertEquals(BotState.WORKING, d.bots[0].state); assertEquals(BotState.WAITING, d.bots[1].state); assertEquals(BotState.STUCK, d.bots[2].state)
        assertEquals(listOf("Plan" to 42, "Tokens" to 91), d.usage)
        assertEquals(3, d.questionTotal)
        assertEquals(listOf("Trader" to 2, "Ops" to 1), d.questionCounts)
        assertEquals("Disk almost full", d.alerts[0].title); assertTrue(d.alerts[0].reason.contains("Ops"))
    }

    @Test fun offsetTimesParse() {
        // 10:30 at +02:00 is 08:30 UTC
        assertEquals(Iso.parse("2026-12-08T08:30:00Z"), Iso.parse("2026-12-08T10:30:00+02:00"))
        assertEquals(Iso.parse("2026-12-08T08:30:00Z"), Iso.parse("2026-12-08T10:30:00.123+02:00"))
        assertEquals(0L, Iso.parse("garbage"))
    }

    @Test fun totalFallsBackToSumOfBreakdown() {
        val d = Feed.parse("""{"x_status":[],"by_team":[{"title":"A","count":4},{"title":"B","count":1}]}""")
        assertEquals(5, d.questionTotal)
    }

    @Test fun cacheRoundTrip() {
        val d = Feed.parse(SAMPLE); val r = Feed.fromCache(Feed.toCache(d))!!
        assertEquals(d.generatedAt, r.generatedAt); assertEquals(d.bots.map { it.name }, r.bots.map { it.name }); assertEquals(d.usage, r.usage)
    }

    @Test fun httpLinkRefused() { assertTrue(FeedClient.fetch("http://x.example/f", "t") is FeedResult.BadLink) }
}
