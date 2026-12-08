package com.voltyinstinct.grokbotwidget

import org.json.JSONArray
import org.json.JSONObject

object Sections {
    val byTab: Map<Tab, List<String>> = mapOf(
        Tab.VOLTY to listOf("headline", "numbers", "highlights"),
        Tab.FUND to listOf("headline", "numbers", "highlights"),
        Tab.USAGE to listOf("gauges", "projection", "history"),
        Tab.REMINDERS to listOf("timed", "standing"),
    )
    fun label(id: String) = when (id) {
        "headline" -> "Headline"; "numbers" -> "Numbers"; "highlights" -> "Highlights"
        "gauges" -> "Gauges"; "projection" -> "Run-out estimate"; "history" -> "7-day history"
        "timed" -> "Timed"; "standing" -> "Standing"; else -> id
    }
}

data class WidgetCfg(
    val style: String = "card",        // card, flat, glass, minimal
    val showHeader: Boolean = true,
    val maxRows: Int = 0,              // 0 = auto by size
    val accent: Int = 0,               // 0 = inherit
    val chipMode: String = "icons",    // icons, labels, hidden (all-in-one)
    val defaultTab: String = "questions",
    val order: Map<String, List<String>> = emptyMap(),   // tab key -> ordered section ids
    val hidden: Set<String> = emptySet(),                // "tab.section"
) {
    fun sections(tab: Tab): List<String> {
        val all = Sections.byTab[tab] ?: return emptyList()
        val ord = order[tab.key]?.filter { it in all } ?: emptyList()
        val full = ord + all.filter { it !in ord }
        return full.filter { "${tab.key}.$it" !in hidden }
    }
    fun toJson(): JSONObject = JSONObject().put("style", style).put("showHeader", showHeader).put("maxRows", maxRows)
        .put("accent", accent).put("chipMode", chipMode).put("defaultTab", defaultTab)
        .put("order", JSONObject().also { o -> order.forEach { (k, v) -> o.put(k, JSONArray(v)) } })
        .put("hidden", JSONArray(hidden.toList()))
    companion object {
        fun fromJson(o: JSONObject?): WidgetCfg {
            if (o == null) return WidgetCfg()
            val ord = HashMap<String, List<String>>()
            o.optJSONObject("order")?.let { oo -> oo.keys().forEach { k -> ord[k] = strList(oo.optJSONArray(k)) } }
            return WidgetCfg(o.optString("style", "card"), o.optBoolean("showHeader", true), o.optInt("maxRows", 0),
                o.optInt("accent", 0), o.optString("chipMode", "icons"), o.optString("defaultTab", "questions"),
                ord, strList(o.optJSONArray("hidden")).toSet())
        }
    }
}

fun strList(a: JSONArray?): List<String> { val l = ArrayList<String>(); if (a != null) for (i in 0 until a.length()) l += a.getString(i); return l }

val WIDGET_KEYS = listOf("all") + Tab.values().map { it.key }

data class Settings(
    val preset: String = "studio",
    val theme: String = "system",          // system, light, dark, dynamic
    val accent: Int = ACCENTS[0].second,
    val font: String = "sans",             // sans, rounded, serif, mono
    val density: String = "comfortable",   // comfortable, compact, large
    val radius: Int = 28,
    val alpha: Int = 100,
    val clock: String = "system",          // system, 12, 24
    val relativeTimes: Boolean = true,
    val haptics: Boolean = true,
    val wakeDefault: Boolean = false,
    val nightGuard: Boolean = true,
    val nightStart: Int = 23 * 60,
    val nightEnd: Int = 7 * 60,
    val refreshMin: Int = 30,              // 0 manual, else 15+
    val staleHint: Boolean = true,
    val confirmInWidget: Boolean = true,
    val templates: List<String> = emptyList(),   // the old quick-note buttons are gone; field kept so saved settings still load
    val scenario: String = "normal",       // normal, busy, empty, offline, error
    val tabEnabled: Map<String, Boolean> = emptyMap(),
    val tabOrder: List<String> = Tab.values().map { it.key },
    val widgets: Map<String, WidgetCfg> = emptyMap(),
    val starBots: List<String> = emptyList(),   // leadership: shown first in the note target list
    val chipBots: List<String> = emptyList(),   // quick-select chips on Notes
    val demo: Boolean = true,              // off = live data only, never demo
    val updateUrl: String = "https://drive.google.com/file/d/1DiK_zW4g-0XScVMUXfTpa1q6KQ3ugaES/view",
) {
    fun enabled(t: Tab) = tabEnabled[t.key] ?: true
    fun orderedTabs(): List<Tab> {
        val ord = tabOrder.map { Tab.fromKey(it) }.distinct()
        return (ord + Tab.values().filter { it !in ord }).filter { enabled(it) }
    }
    fun widget(key: String) = widgets[key] ?: WidgetCfg(defaultTab = if (key == "all") "questions" else key)

    fun toJson(): String = JSONObject().put("preset", preset).put("theme", theme).put("accent", accent).put("font", font)
        .put("density", density).put("radius", radius).put("alpha", alpha).put("clock", clock)
        .put("relativeTimes", relativeTimes).put("haptics", haptics).put("wakeDefault", wakeDefault)
        .put("nightGuard", nightGuard).put("nightStart", nightStart).put("nightEnd", nightEnd)
        .put("refreshMin", refreshMin).put("staleHint", staleHint).put("confirmInWidget", confirmInWidget)
        .put("templates", JSONArray(templates)).put("scenario", scenario)
        .put("tabEnabled", JSONObject().also { o -> tabEnabled.forEach { (k, v) -> o.put(k, v) } })
        .put("tabOrder", JSONArray(tabOrder))
        .put("widgets", JSONObject().also { o -> widgets.forEach { (k, v) -> o.put(k, v.toJson()) } })
        .put("starBots", JSONArray(starBots)).put("chipBots", JSONArray(chipBots)).put("demo", demo).put("updateUrl", updateUrl).toString()

    companion object {
        val ACCENTS: List<Pair<String, Int>> = listOf(
            "Signal" to 0xFF5B4BDB.toInt(), "Ember" to 0xFFD84315.toInt(), "Mint" to 0xFF00897B.toInt(),
            "Sky" to 0xFF0277BD.toInt(), "Rose" to 0xFFC2185B.toInt(), "Amber" to 0xFFF9A825.toInt(),
        )
        fun isValidExport(s: String): Boolean = try {
            val o = JSONObject(s); o.has("preset") && o.has("theme") && o.has("tabOrder")
        } catch (e: Exception) { false }
        fun fromJson(s: String?): Settings {
            if (s.isNullOrBlank()) return Settings()
            return try {
                val o = JSONObject(s); val d = Settings()
                val te = HashMap<String, Boolean>(); o.optJSONObject("tabEnabled")?.let { x -> x.keys().forEach { k -> te[k] = x.getBoolean(k) } }
                val w = HashMap<String, WidgetCfg>(); o.optJSONObject("widgets")?.let { x -> x.keys().forEach { k -> w[k] = WidgetCfg.fromJson(x.optJSONObject(k)) } }
                Settings(o.optString("preset", d.preset), o.optString("theme", d.theme), o.optInt("accent", d.accent),
                    o.optString("font", d.font), o.optString("density", d.density), o.optInt("radius", d.radius),
                    o.optInt("alpha", d.alpha), o.optString("clock", d.clock), o.optBoolean("relativeTimes", d.relativeTimes),
                    o.optBoolean("haptics", d.haptics), o.optBoolean("wakeDefault", d.wakeDefault),
                    o.optBoolean("nightGuard", d.nightGuard), o.optInt("nightStart", d.nightStart), o.optInt("nightEnd", d.nightEnd),
                    o.optInt("refreshMin", d.refreshMin), o.optBoolean("staleHint", d.staleHint),
                    o.optBoolean("confirmInWidget", d.confirmInWidget),
                    emptyList(), o.optString("scenario", d.scenario), te,
                    o.optJSONArray("tabOrder")?.let { strList(it) } ?: d.tabOrder, w, o.optJSONArray("starBots")?.let { strList(it) } ?: d.starBots, o.optJSONArray("chipBots")?.let { strList(it) } ?: d.chipBots, o.optBoolean("demo", d.demo), o.optString("updateUrl", d.updateUrl))
            } catch (e: Exception) { Settings() }
        }

        val PRESETS = listOf("studio", "midnight", "paper", "terminal", "sunset")
        fun preset(name: String, base: Settings): Settings = when (name) {
            "midnight" -> base.copy(preset = name, theme = "dark", accent = ACCENTS[3].second, radius = 24, font = "sans", density = "comfortable", alpha = 100)
            "paper" -> base.copy(preset = name, theme = "light", accent = ACCENTS[5].second, radius = 16, font = "serif", density = "comfortable", alpha = 100)
            "terminal" -> base.copy(preset = name, theme = "dark", accent = ACCENTS[2].second, radius = 8, font = "mono", density = "compact", alpha = 100)
            "sunset" -> base.copy(preset = name, theme = "system", accent = ACCENTS[1].second, radius = 32, font = "rounded", density = "comfortable", alpha = 100)
            else -> base.copy(preset = "studio", theme = "system", accent = ACCENTS[0].second, radius = 28, font = "sans", density = "comfortable", alpha = 100)
        }
    }
}
