package com.darshan.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var chat: TextView
    private lateinit var input: EditText
    private lateinit var language: Spinner
    private var tts: TextToSpeech? = null
    private val speechRequest = 4101
    private val micPermissionRequest = 4102
    private val languageTags = listOf("gu-IN", "hi-IN", "en-IN")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        addMessage("JARVIS", "નમસ્તે! હું JARVIS છું. ગુજરાતી, હિન્દી અથવા English માં વાત કરો.")
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
            setBackgroundColor(0xFF101827.toInt())
        }
        val title = TextView(this).apply {
            text = "JARVIS"
            textSize = 32f
            gravity = Gravity.CENTER
            setTextColor(0xFF63D8FF.toInt())
            setPadding(0, 8, 0, 4)
        }
        val subtitle = TextView(this).apply {
            text = "PERSONAL VOICE ASSISTANT"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8C7D9.toInt())
            setPadding(0, 0, 0, 18)
        }
        language = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                listOf("ગુજરાતી", "हिन्दी", "English"))
        }
        chat = TextView(this).apply {
            textSize = 16f
            setTextColor(0xFFF1F5F9.toInt())
            setPadding(14, 14, 14, 14)
            text = ""
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFF1B293B.toInt())
            addView(chat)
        }
        input = EditText(this).apply {
            hint = "અહીં લખો અથવા માઇક દબાવો..."
            setHintTextColor(0xFF9AAABD.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 16f
            maxLines = 3
            setPadding(14, 10, 14, 10)
        }
        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener {
                val message = input.text.toString().trim()
                if (message.isNotEmpty()) {
                    input.setText("")
                    handleMessage(message)
                }
            }
        }
        val mic = Button(this).apply {
            text = "🎙  SPEAK"
            setOnClickListener { startVoiceInput() }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(mic, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(send, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(language)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            .apply { setMargins(0, 14, 0, 12) })
        root.addView(input)
        root.addView(row)
        setContentView(root)
    }

    private fun selectedLanguageTag(): String =
        languageTags.getOrElse(language.selectedItemPosition) { "gu-IN" }

    private fun startVoiceInput() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), micPermissionRequest)
        } else launchVoiceInput()
    }

    private fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, selectedLanguageTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, selectedLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "JARVIS સાંભળી રહ્યો છે...")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, speechRequest)
        } catch (_: Exception) {
            addMessage("JARVIS", "આ ફોનમાં Voice Recognition સેવા ઉપલબ્ધ નથી.")
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == micPermissionRequest && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) launchVoiceInput()
        else if (requestCode == micPermissionRequest)
            addMessage("JARVIS", "વોઇસ માટે Microphone permission જરૂરી છે. Settings માંથી મંજૂરી આપો.")
    }

    @Deprecated("Uses Android speech recognition activity result.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) handleMessage(spoken)
        }
    }

    private fun handleMessage(message: String) {
        addMessage("તમે", message)
        val answer = processCommand(message)
        addMessage("JARVIS", answer)
        speak(answer)
    }

    private fun processCommand(raw: String): String {
        val text = raw.lowercase(Locale.ROOT)
        return when {
            text.contains("સમય") || text.contains("time") || text.contains("वक्त") ->
                "હાલનો સમય ${java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())} છે."
            text.contains("તારીખ") || text.contains("date") || text.contains("तारीख") ->
                "આજની તારીખ ${java.text.SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(java.util.Date())} છે."
            text.contains("youtube") || text.contains("યુટ્યુબ") ->
                openApp("com.google.android.youtube", "https://www.youtube.com", "YouTube")
            text.contains("whatsapp") || text.contains("વોટ્સએપ") ->
                openApp("com.whatsapp", "https://www.whatsapp.com", "WhatsApp")
            text.contains("camera") || text.contains("કેમેરા") || text.contains("कैमरा") -> openCamera()
            text.contains("setting") || text.contains("સેટિંગ") || text.contains("सेटिंग") -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                "મોબાઇલ Settings ખોલી રહ્યો છું."
            }
            text.contains("call") || text.contains("કોલ") || text.contains("फोन") ->
                "કોલ કરવા માટે Phone એપ ખોલો અથવા નંબર સાથે કહો."
            text.contains("hello") || text.contains("હેલો") || text.contains("નમસ્તે") ->
                "નમસ્તે! હું તમારી મદદ માટે તૈયાર છું."
            else -> "તમારી વાત સમજી. અત્યારે હું Starter Mode માં છું. આગળના અપડેટમાં AI Brain જોડશું."
        }
    }

    private fun openApp(packageName: String, webUrl: String, appName: String): String {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            startActivity(launch)
            return "$appName ખોલી રહ્યો છું."
        }
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
        return "$appName ખોલી રહ્યો છું."
    }

    private fun openCamera(): String {
        return try {
            startActivity(Intent("android.media.action.IMAGE_CAPTURE"))
            "કેમેરા ખોલી રહ્યો છું."
        } catch (_: Exception) { "કેમેરા એપ મળી નથી." }
    }

    private fun addMessage(who: String, message: String) {
        chat.append("$who: $message\n\n")
    }

    private fun speak(message: String) {
        val result = tts?.setLanguage(Locale.forLanguageTag(selectedLanguageTag()))
        if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED)
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.setLanguage(Locale.forLanguageTag("gu-IN"))
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
