package com.voltyinstinct.grokbotwidget

/** Pure logic, unit tested. */
object Backoff {
    const val BASE_MS = 30_000L
    const val CAP_MS = 30 * 60_000L
    fun delayMs(attempts: Int): Long {
        if (attempts <= 0) return 0L
        val shift = (attempts - 1).coerceAtMost(10)
        return (BASE_MS shl shift).coerceAtMost(CAP_MS)
    }
}

object NightGuard {
    /** True when minuteOfDay is inside [start, end). Windows may wrap midnight. start == end means never. */
    fun isQuiet(minuteOfDay: Int, startMin: Int, endMin: Int): Boolean {
        if (startMin == endMin) return false
        return if (startMin < endMin) minuteOfDay in startMin until endMin
        else minuteOfDay >= startMin || minuteOfDay < endMin
    }

    /** The wake value a new composer starts with. Night guard forces quiet. */
    fun startingWake(wakeDefault: Boolean, guardOn: Boolean, minuteOfDay: Int, startMin: Int, endMin: Int): Boolean =
        if (guardOn && isQuiet(minuteOfDay, startMin, endMin)) false else wakeDefault
}

object Projection {
    /** Days until the cap is hit at the average pace of the daily history. Null when not meaningful. */
    fun daysLeft(usedK: Int, capK: Int, dailyK: List<Int>): Double? {
        if (dailyK.isEmpty() || capK <= usedK) return if (capK <= usedK) 0.0 else null
        val avg = dailyK.average()
        if (avg <= 0.0) return null
        return (capK - usedK) / avg
    }

    fun describe(days: Double?, resetDays: Int): String {
        if (days == null) return "Pace is too low to project"
        if (days <= 0.0) return "Quota reached"
        if (days > resetDays) return "On pace to last until reset"
        val d = Math.round(days).toInt().coerceAtLeast(1)
        return "At this pace it runs out in about $d day" + if (d == 1) "" else "s"
    }
}

object Versions {
    fun isNewer(candidate: Long, installed: Long) = candidate > installed
}

object DriveLink {
    private val file = Regex("""drive\.google\.com/file/d/([A-Za-z0-9_-]+)""")
    private val open = Regex("""drive\.google\.com/open\?(?:.*&)?id=([A-Za-z0-9_-]+)""")
    private val uc = Regex("""drive\.google\.com/uc\?(?:.*&)?id=([A-Za-z0-9_-]+)""")

    fun normalize(raw: String): String {
        val u = raw.trim()
        val id = file.find(u)?.groupValues?.get(1) ?: open.find(u)?.groupValues?.get(1) ?: uc.find(u)?.groupValues?.get(1)
        return if (id != null) "https://drive.usercontent.google.com/download?id=$id&export=download&confirm=t" else u
    }

    fun isHttps(u: String) = u.trim().startsWith("https://")
}

object RelTime {
    fun relative(now: Long, then: Long): String {
        val m = ((now - then) / 60_000L).coerceAtLeast(0)
        return when {
            m < 1 -> "just now"
            m < 60 -> "$m min ago"
            m < 60 * 24 -> "${m / 60} h ago"
            else -> "${m / (60 * 24)} d ago"
        }
    }

    fun clock(minuteOfDay: Int, h24: Boolean): String {
        val h = minuteOfDay / 60; val mm = minuteOfDay % 60
        return if (h24) "%02d:%02d".format(h, mm) else {
            val hh = if (h % 12 == 0) 12 else h % 12
            "%d:%02d %s".format(hh, mm, if (h < 12) "AM" else "PM")
        }
    }
}
