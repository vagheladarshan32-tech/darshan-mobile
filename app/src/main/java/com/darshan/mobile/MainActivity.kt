package com.darshan.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var answer: TextView
    private lateinit var keyInput: EditText
    private lateinit var tts: TextToSpeech
    private val executor = Executors.newSingleThreadExecutor()
    private val speechRequest = 5101
    private var selectedLanguage = "Gujarati (India)"
    private fun langTag() = when(selectedLanguage) {
        "Hindi (India)" -> "hi-IN"
        "English (India)" -> "en-IN"
        else -> "gu-IN"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildScreen()
        keyInput.setText(SecureKeyStore(this).get())
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 22)
            setBackgroundColor(0xFF101827.toInt())
        }
        fun label(value:String,size:Float=15f)=TextView(this).apply {
            text=value; textSize=size; setTextColor(0xFFFFFFFF.toInt()); setPadding(4,10,4,10)
        }
        root.addView(label("JARVIS",34f).apply { gravity=Gravity.CENTER; setTextColor(0xFF63D8FF.toInt()) })
        root.addView(label("PERSONAL AI ASSISTANT").apply { gravity=Gravity.CENTER })
        status=label("Ready. SPEAK દબાવીને વાત કરો.")
        root.addView(status)
        answer=label("JARVIS જવાબ અહીં બતાવશે.")
        root.addView(answer)
        val speak=Button(this).apply { text="🎙 SPEAK"; setOnClickListener { startSpeechInput() } }
        root.addView(speak,match())
        val test=Button(this).apply { text="TEST AI"; setOnClickListener {
            askJarvis("ગુજરાતીમાં ટૂંકું અભિવાદન આપો.")
        } }
        root.addView(test,match())
        root.addView(label("AI SETTINGS",20f))
        keyInput=EditText(this).apply {
            hint="Gemini API Key"; setHintTextColor(0xFF9AAABD.toInt())
            setTextColor(0xFFFFFFFF.toInt()); inputType= android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(keyInput,match())
        val save=Button(this).apply { text="SAVE API KEY"; setOnClickListener {
            val key=keyInput.text.toString().trim()
            if(key.isBlank()) status.text="API Key દાખલ કરો."
            else { SecureKeyStore(this@MainActivity).save(key); status.text="API Key આ ફોનમાં encrypted રીતે save થઈ ગઈ." }
        } }
        root.addView(save,match())
        val language=Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,
                listOf("Gujarati (India)","Hindi (India)","English (India)"))
            onItemSelectedListener=object: android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent:android.widget.AdapterView<*>?) {}
                override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:android.view.View?,position:Int,id:Long) {
                    selectedLanguage= listOf("Gujarati (India)","Hindi (India)","English (India)")[position]
                }
            }
        }
        root.addView(label("VOICE LANGUAGE"))
        root.addView(language,match())
        root.addView(label("OFFLINE 2B AI: આ build માં હજી જોડાયેલું નથી. Internet વગર AI જવાબ માટે આગળ model/runtime ઉમેરવું પડશે.",13f))
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun match()=LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun startSpeechInput() {
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO),speechRequest); return
        }
        if(!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text="Speech Recognition service ઉપલબ્ધ નથી. Google appમાં voice typing enable કરો."; return
        }
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE,langTag())
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,langTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT,"JARVIS ને બોલો")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
        }
        try { startActivityForResult(intent,speechRequest) } catch(e:Exception) {
            status.text="Voice input શરૂ ન થયું: ${e.localizedMessage}"
        }
    }
    @Deprecated("Deprecated Android callback retained for broad device compatibility")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==speechRequest && resultCode==RESULT_OK) {
            val spoken=data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if(spoken.isNotBlank()) askJarvis(spoken) else status.text="અવાજ સમજાયો નહીં. ફરી SPEAK દબાવો."
        }
    }
    private fun askJarvis(prompt:String) {
        val key=SecureKeyStore(this).get()
        if(key.isNullOrBlank()) { status.text="પહેલા AI SETTINGS માં Gemini API Key SAVE કરો."; return }
        status.text="JARVIS વિચારી રહ્યું છે..."
        executor.execute {
            try {
                val result=GeminiClient.ask(key,prompt,langTag())
                runOnUiThread { answer.text=result; status.text="JARVIS જવાબ તૈયાર છે."; speak(result) }
            } catch(e:Exception) {
                runOnUiThread { status.text="AI Error: ${e.message ?: "કનેક્શન તપાસો"}" }
            }
        }
    }
    private fun speak(text:String) {
        if(::tts.isInitialized) {
            tts.language=Locale.forLanguageTag(langTag())
            tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"jarvis-reply")
        }
    }
    override fun onInit(statusCode:Int) {
        if(statusCode==TextToSpeech.SUCCESS) tts.language=Locale.forLanguageTag("gu-IN")
    }
    override fun onDestroy() {
        executor.shutdownNow()
        if(::tts.isInitialized) tts.shutdown()
        super.onDestroy()
    }
}
