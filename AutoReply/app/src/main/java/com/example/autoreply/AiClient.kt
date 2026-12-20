package com.example.autoreply

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** history: قائمة (role, text) حيث role = "user" أو "assistant"، وتبدأ بـ user */
object AiClient {

    fun reply(prefs: Prefs, history: List<Pair<String, String>>): String {
        val key = prefs.apiKey.trim()
        if (key.isEmpty()) throw RuntimeException("مفتاح الـ API فاضي")
        val model = prefs.model.trim()
        if (model.isEmpty()) throw RuntimeException("اسم الموديل فاضي")
        return if (prefs.provider == "claude") claude(prefs, key, model, history)
        else openai(prefs, key, model, history)
    }

    private fun claude(prefs: Prefs, key: String, model: String, h: List<Pair<String, String>>): String {
        val msgs = JSONArray()
        h.forEach { (role, text) -> msgs.put(JSONObject().put("role", role).put("content", text)) }
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 300)
            .put("system", prefs.systemPrompt)
            .put("messages", msgs)
            .toString()
        val res = JSONObject(
            post(
                "https://api.anthropic.com/v1/messages",
                mapOf("x-api-key" to key, "anthropic-version" to "2023-06-01"),
                body
            )
        )
        val arr = res.getJSONArray("content")
        val sb = StringBuilder()
        for (i in 0 until arr.length()) {
            val b = arr.getJSONObject(i)
            if (b.optString("type") == "text") sb.append(b.getString("text"))
        }
        return sb.toString().trim()
    }

    private fun openai(prefs: Prefs, key: String, model: String, h: List<Pair<String, String>>): String {
        val msgs = JSONArray()
        msgs.put(JSONObject().put("role", "system").put("content", prefs.systemPrompt))
        h.forEach { (role, text) -> msgs.put(JSONObject().put("role", role).put("content", text)) }
        val body = JSONObject()
            .put("model", model)
            .put("max_tokens", 300)
            .put("messages", msgs)
            .toString()
        val url = prefs.baseUrl.trim().trimEnd('/') + "/chat/completions"
        val res = JSONObject(post(url, mapOf("Authorization" to "Bearer $key"), body))
        return res.getJSONArray("choices").getJSONObject(0)
            .getJSONObject("message").getString("content").trim()
    }

    private fun post(url: String, headers: Map<String, String>, body: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 15000
            c.readTimeout = 40000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            headers.forEach { (k, v) -> c.setRequestProperty(k, v) }
            c.outputStream.use { it.write(body.toByteArray()) }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw RuntimeException("HTTP $code: ${text.take(200)}")
            return text
        } finally {
            c.disconnect()
        }
    }
}
