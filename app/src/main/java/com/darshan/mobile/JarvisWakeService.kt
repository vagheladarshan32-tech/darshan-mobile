package com.darshan.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JarvisWakeService : Service(), TextToSpeech.OnInitListener {
    companion object {
        const val ACTION_START = "com.darshan.mobile.START_WAKE"
        const val ACTION_STOP = "com.darshan.mobile.STOP_WAKE"
        private const val CHANNEL_ID = "jarvis_wake_channel"
        private const val NOTIFICATION_ID = 7201
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var listening = false
    private var waitingForCommand = false
    private var stopped = false
    private var languageTag = "gu-IN"

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        tts = TextToSpeech(this, this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAssistant()
                return START_NOT_STICKY
            }
            else -> {
                stopped = false
                startForeground(NOTIFICATION_ID, buildNotification())
                if (!SpeechRecognizer.isRecognitionAvailable(this)) {
                    speak("આ ફોનમાં Speech Recognition સેવા ઉપલબ્ધ નથી.")
                    stopAssistant()
                    return START_NOT_STICKY
                }
                startRecognition()
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "JARVIS Always Listening", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when JARVIS is waiting for its wake phrase"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, JarvisWakeService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(
            this, 7202, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = PendingIntent.getActivity(
            this, 7203, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("JARVIS is on standby")
            .setContentText("Say “Hey Jarvis” to activate. Microphone is in use.")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "STOP", stopPending)
            .build()
    }

    private fun startRecognition() {
        if (stopped || listening) return
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) { listening = true }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening = false }
                    override fun onError(error: Int) {
                        listening = false
                        if (!stopped) handler.postDelayed({ startRecognition() }, 1200)
                    }
                    override fun onResults(results: android.os.Bundle?) {
                        listening = false
                        val phrases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val phrase = phrases?.firstOrNull().orEmpty()
                        handleRecognizedSpeech(phrase)
                    }
                    override fun onPartialResults(partialResults: android.os.Bundle?) {}
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                })
            }
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        try {
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            listening = false
            handler.postDelayed({ startRecognition() }, 1800)
        }
    }

    private fun handleRecognizedSpeech(raw: String) {
        if (stopped) return
        val phrase = raw.trim()
        if (phrase.isBlank()) {
            handler.postDelayed({ startRecognition() }, 500)
            return
        }
        val normalized = phrase.lowercase(Locale.ROOT)
        val wakeWords = listOf("hey jarvis", "ok jarvis", "hello jarvis", "jarvis",
            "હે જાર્વિસ", "હે જાર્વીસ", "જાર્વિસ", "જાર્વીસ",
            "हे जार्विस", "ओके जार्विस", "जार्विस")
        val wake = wakeWords.firstOrNull { normalized.contains(it) }

        if (!waitingForCommand && wake != null) {
            val command = normalized.substringAfter(wake).trim()
            waitingForCommand = command.isBlank()
            if (command.isBlank()) {
                speak("Yes sir, હું સાંભળી રહ્યો છું.")
            } else {
                respondToCommand(command)
            }
            return
        }
        if (waitingForCommand) {
            waitingForCommand = false
            respondToCommand(normalized)
        } else {
            handler.postDelayed({ startRecognition() }, 350)
        }
    }

    private fun respondToCommand(command: String) {
        val answer = when {
            command.contains("time") || command.contains("સમય") || command.contains("समय") ->
                "હાલનો સમય " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + " છે."
            command.contains("date") || command.contains("તારીખ") || command.contains("तारीख") ->
                "આજની તારીખ " + SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date()) + " છે."
            command.contains("hello") || command.contains("નમસ્તે") || command.contains("नमस्ते") ->
                "નમસ્તે સર! હું તૈયાર છું."
            else -> "તમારો આદેશ મળ્યો. હાલ JARVIS Wake Word Starter Mode માં છે. સંપૂર્ણ AI Brain આગળના અપડેટમાં જોડાશે."
        }
        speak(answer)
    }

    private fun speak(message: String) {
        val engine = tts
        if (engine == null) {
            handler.postDelayed({ startRecognition() }, 1200)
            return
        }
        engine.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_voice_reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.setLanguage(Locale.forLanguageTag("gu-IN"))
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    handler.post { if (!stopped) handler.postDelayed({ startRecognition() }, 700) }
                }
                @Deprecated("Deprecated by Android")
                override fun onError(utteranceId: String?) {
                    handler.post { if (!stopped) startRecognition() }
                }
            })
            if (!stopped) startRecognition()
        }
    }

    private fun stopAssistant() {
        stopped = true
        listening = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel(); recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        tts?.stop()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopped = true
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.destroy() } catch (_: Exception) {}
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
