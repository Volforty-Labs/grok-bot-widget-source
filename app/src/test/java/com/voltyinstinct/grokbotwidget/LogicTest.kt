package com.voltyinstinct.grokbotwidget

import org.junit.Assert.*
import org.junit.Test

class LogicTest {
    @Test fun backoffGrowsAndCaps() {
        assertEquals(0L, Backoff.delayMs(0))
        assertEquals(30_000L, Backoff.delayMs(1))
        assertEquals(60_000L, Backoff.delayMs(2))
        assertEquals(Backoff.CAP_MS, Backoff.delayMs(20))
    }
    @Test fun nightGuardWrapsMidnight() {
        val s = 23 * 60; val e = 7 * 60
        assertTrue(NightGuard.isQuiet(23 * 60 + 30, s, e))
        assertTrue(NightGuard.isQuiet(3 * 60, s, e))
        assertFalse(NightGuard.isQuiet(12 * 60, s, e))
        assertFalse(NightGuard.isQuiet(7 * 60, s, e))
        assertFalse(NightGuard.isQuiet(5, 100, 100))
    }
    @Test fun startingWakeRespectsGuard() {
        assertFalse(NightGuard.startingWake(true, true, 2 * 60, 23 * 60, 7 * 60))
        assertTrue(NightGuard.startingWake(true, true, 12 * 60, 23 * 60, 7 * 60))
        assertTrue(NightGuard.startingWake(true, false, 2 * 60, 23 * 60, 7 * 60))
        assertFalse(NightGuard.startingWake(false, true, 12 * 60, 23 * 60, 7 * 60))
    }
    @Test fun projection() {
        val d = Projection.daysLeft(600, 1000, listOf(100, 100, 100))!!
        assertEquals(4.0, d, 0.001)
        assertTrue(Projection.describe(d, 9).contains("4 days"))
        assertEquals("On pace to last until reset", Projection.describe(30.0, 9))
        assertEquals(0.0, Projection.daysLeft(1000, 1000, listOf(1))!!, 0.0)
    }
    @Test fun driveLinks() {
        val n = DriveLink.normalize("https://drive.google.com/file/d/AbC_123-x/view?usp=sharing")
        assertTrue(n.contains("id=AbC_123-x"))
        assertTrue(DriveLink.normalize("https://example.com/a.apk") == "https://example.com/a.apk")
        assertTrue(DriveLink.normalize("https://drive.google.com/open?id=Zed9").contains("id=Zed9"))
    }
    @Test fun versions() { assertTrue(Versions.isNewer(2, 1)); assertFalse(Versions.isNewer(1, 1)) }
    @Test fun answerJsonShape() {
        val o = org.json.JSONObject(AnswerJson.body("Yes", false))
        assertFalse(o.has("id")); assertTrue(o.has("wake")); assertEquals(false, o.getBoolean("wake"))
    }
    @Test fun questionsRoundTrip() {
        val q = listOf(Question("q1", "A", "t", listOf("x", "y"), 1_700_000_000_000L))
        val back = QuestionsJson.parse(QuestionsJson.write(q))
        assertEquals(q[0].id, back[0].id); assertEquals(q[0].options, back[0].options)
    }
    @Test fun relTime() { assertEquals("5 min ago", RelTime.relative(1_000_000, 1_000_000 - 5 * 60_000)); assertEquals("1:05 PM", RelTime.clock(13 * 60 + 5, false)) }
    @Test fun settingsExportRoundTrip() {
        val a = Settings().copy(preset = "paper", radius = 12, haptics = false, chipBots = listOf("a", "b"))
        val j = a.toJson()
        assertTrue(Settings.isValidExport(j))
        val b = Settings.fromJson(j)
        assertEquals(a.preset, b.preset); assertEquals(12, b.radius); assertFalse(b.haptics); assertEquals(listOf("a", "b"), b.chipBots)
        assertFalse(Settings.isValidExport("hello")); assertFalse(Settings.isValidExport("{\"x\":1}"))
    }
}
