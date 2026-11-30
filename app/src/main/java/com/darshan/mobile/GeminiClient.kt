package com.darshan.mobile

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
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
        var lastError:Exception?=null
        for(attempt in 0..2) {
            var conn:HttpURLConnection?=null
            try {
                conn=(URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent").openConnection() as HttpURLConnection)
                conn.requestMethod="POST"
                conn.connectTimeout=30000
                conn.readTimeout=90000
                conn.doOutput=true
                conn.setRequestProperty("Content-Type","application/json")
                conn.setRequestProperty("x-goog-api-key",apiKey)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code=conn.responseCode
                val stream=if(code in 200..299) conn.inputStream else conn.errorStream
                val response=stream.bufferedReader().use { it.readText() }
                if(code in 500..599 || code==429) {
                    val message=try { JSONObject(response).optJSONObject("error")?.optString("message") ?: "Server busy" }
                        catch(_:Exception) { "Server busy" }
                    throw RetryableGeminiException("HTTP $code: $message")
                }
                if(code !in 200..299) throw IllegalStateException("HTTP $code: "+try {
                    JSONObject(response).optJSONObject("error")?.optString("message") ?: response.take(240)
                } catch(_:Exception) { response.take(240) })
                val json=JSONObject(response)
                return json.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text").trim()
            } catch(e:SocketTimeoutException) {
                lastError=e
            } catch(e:RetryableGeminiException) {
                lastError=e
            } finally { conn?.disconnect() }
            if(attempt<2) Thread.sleep(2000L * (1L shl attempt))
        }
        throw IllegalStateException("Gemini જવાબ આપવામાં સમય લઈ રહ્યું છે. Internet તપાસીને થોડી વાર પછી ફરી પ્રયાસ કરો. વિગત: ${lastError?.message ?: "Timeout"}")
    }
    private class RetryableGeminiException(message:String):Exception(message)
}
