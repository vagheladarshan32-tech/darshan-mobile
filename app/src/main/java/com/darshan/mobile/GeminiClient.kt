package com.darshan.mobile

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {
    fun ask(apiKey:String, prompt:String, languageTag:String):String {
        val language=when(languageTag) {
            "hi-IN" -> "Hindi"
            "en-IN" -> "English"
            else -> "Gujarati"
        }
        val body=JSONObject().put("contents",
            org.json.JSONArray().put(JSONObject().put("parts",
                org.json.JSONArray().put(JSONObject().put("text",
                    "You are JARVIS, a helpful personal phone assistant. Reply in $language. Be concise. User says: $prompt")))))
        val conn=(URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent").openConnection() as HttpURLConnection)
        try {
            conn.requestMethod="POST"
            conn.connectTimeout=20000
            conn.readTimeout=30000
            conn.doOutput=true
            conn.setRequestProperty("Content-Type","application/json")
            conn.setRequestProperty("x-goog-api-key",apiKey)
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code=conn.responseCode
            val stream=if(code in 200..299) conn.inputStream else conn.errorStream
            val response=stream.bufferedReader().use { it.readText() }
            if(code !in 200..299) throw IllegalStateException("HTTP $code: "+try {
                JSONObject(response).optJSONObject("error")?.optString("message") ?: response.take(240)
            } catch(_:Exception) { response.take(240) })
            val json=JSONObject(response)
            return json.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
        } finally { conn.disconnect() }
    }
}
