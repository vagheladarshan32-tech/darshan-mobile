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
        val body=JSONObject()
            .put("model","gemini-3.8-flash")
            .put("store",false)
            .put("input","You are JARVIS, a helpful personal phone assistant. Reply in $language. Be concise. User says: $prompt")

        var lastError:String?=null
        for(attempt in 0..2) {
            var conn:HttpURLConnection?=null
            try {
                conn=URL("https://generativelanguage.googleapis.com/v1beta/interactions")
                    .openConnection() as HttpURLConnection
                conn.requestMethod="POST"
                conn.connectTimeout=30000
                conn.readTimeout=90000
                conn.doOutput=true
                conn.setRequestProperty("Content-Type","application/json")
                conn.setRequestProperty("x-goog-api-key",apiKey)
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val code=conn.responseCode
                val stream=if(code in 200..299) conn.inputStream else conn.errorStream
                val response=stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                if(code in 500..599 || code==429) {
                    lastError="HTTP $code: "+extractError(response)
                    throw RetryRequest()
                }
                if(code !in 200..299) {
                    throw IllegalStateException("HTTP $code: "+extractError(response))
                }

                val json=JSONObject(response)
                val steps=json.optJSONArray("steps")
                    ?: throw IllegalStateException("Gemini response માં steps મળ્યા નથી.")
                for(i in steps.length()-1 downTo 0) {
                    val step=steps.optJSONObject(i) ?: continue
                    if(step.optString("type")=="model_output") {
                        val parts=step.optJSONArray("content") ?: continue
                        val texts=StringBuilder()
                        for(j in 0 until parts.length()) {
                            val part=parts.optJSONObject(j) ?: continue
                            if(part.optString("type")=="text") texts.append(part.optString("text"))
                        }
                        if(texts.isNotBlank()) return texts.toString().trim()
                    }
                }
                throw IllegalStateException("Gemini એ લખિત જવાબ આપ્યો નથી. Status: "+json.optString("status"))
            } catch(e:RetryRequest) {
                // Retry transient server / rate-limit failures with backoff.
            } catch(e:SocketTimeoutException) {
                lastError="Request timeout"
            } finally {
                conn?.disconnect()
            }
            if(attempt<2) Thread.sleep(2000L * (1L shl attempt))
        }
        throw IllegalStateException("Gemini સર્વર અત્યારે જવાબ આપી રહ્યું નથી. થોડી વાર પછી ફરી પ્રયાસ કરો. "+(lastError ?: "Temporary server error"))
    }

    private fun extractError(response:String):String {
        return try {
            JSONObject(response).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: response.take(250)
        } catch(_:Exception) { response.take(250) }
    }
    private class RetryRequest:Exception()
}
