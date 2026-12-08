package com.voltyinstinct.grokbotwidget

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class GrokApiTest {
    @Test fun joinTrimsSlash() {
        assertEquals("https://bot.example.com/api/questions", GrokApi.join("https://bot.example.com/api/", "/questions"))
        assertEquals("https://bot.example.com/api/questions", GrokApi.join("https://bot.example.com/api", "/questions"))
    }
    @Test fun answerPayload() {
        val j = JSONObject(GrokApi.answerBody("Ship it", true))
        assertEquals("Ship it", j.getString("answer")); assertEquals(true, j.getBoolean("wake"))
    }
    @Test fun notePayload() {
        val j = JSONObject(GrokApi.noteBody("call the bank", false))
        assertEquals("call the bank", j.getString("text")); assertEquals(false, j.getBoolean("wake"))
    }
    @Test fun demoIsDefault() { assertEquals(true, Settings().demo) }
    @Test fun oldSettingsStillLoadWithoutTemplates() {
        val st = Settings.fromJson("""{"preset":"studio","theme":"dark","tabOrder":["notes","questions"],"templates":["Pause the Fund bot"]}""")
        assertEquals(true, st.templates.isEmpty()); assertEquals("notes", st.orderedTabs().first().key)
    }
    @Test fun starredBotsSortFirst() {
        val s = Settings(starBots = listOf("Zed"))
        assertEquals(listOf("Zed", "Alpha", "Beta"), sortedBots(listOf("Beta", "Zed", "Alpha"), s))
    }
}
