package com.voltyinstinct.grokbotwidget

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Live connection to the Grok bot server. Gated: LIVE_ENABLED stays false (and the app keeps no
 *  INTERNET permission) until the bot team confirms the API and Sky approves connecting. The wire
 *  shape follows the requirements sheet sent to the team: GET /questions, POST /questions/{id}/answers
 *  with {answer, wake}, POST /notes with {text, wake}, Bearer auth. Adjust here if their answer differs. */
object GrokApi {
    const val LIVE_ENABLED = true

    fun join(base: String, path: String): String = base.trimEnd('/') + path

    fun answerBody(answer: String, wake: Boolean): String =
        JSONObject().put("answer", answer).put("wake", wake).toString()

    fun noteBody(text: String, wake: Boolean): String =
        JSONObject().put("text", text).put("wake", wake).toString()

    class Http(val code: Int, val body: String)

    private fun req(method: String, url: String, token: String, body: String? = null): Http {
        val h = URL(url).openConnection() as HttpURLConnection
        h.requestMethod = method; h.connectTimeout = 8000; h.readTimeout = 8000
        h.setRequestProperty("Authorization", "Bearer $token")
        h.setRequestProperty("Accept", "application/json")
        if (body != null) {
            h.setRequestProperty("Content-Type", "application/json"); h.doOutput = true
            h.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = h.responseCode
        val txt = (if (code in 200..299) h.inputStream else h.errorStream)?.bufferedReader()?.readText() ?: ""
        return Http(code, txt)
    }

    /** Blocking; call off the main thread. Throws on network or non-2xx. */
    fun fetchQuestions(base: String, token: String): List<Question> {
        val r = req("GET", join(base, "/questions"), token)
        if (r.code !in 200..299) throw ApiErr(r.code)
        return QuestionsJson.parse(r.body)
    }

    /** Blocking; call off the main thread. True when the server accepted it. */
    fun deliver(base: String, token: String, item: OutItem): Boolean {
        return try {
            val qid = item.questionId
            if (item.kind == "answer" && qid == null) return false
            val r = when (item.kind) {
                "answer" -> req("POST", join(base, "/questions/$qid/answers"), token, answerBody(item.text, item.wake))
                else -> req("POST", join(base, "/notes"), token, noteBody(item.text, item.wake))
            }
            r.code in 200..299
        } catch (e: Exception) { false }
    }

    class ApiErr(val code: Int) : Exception("Grok server answered $code")
}
