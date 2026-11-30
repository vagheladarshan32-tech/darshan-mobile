package com.darshan.mobile

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val micRequest = 5101
    private val notificationRequest = 5102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 22)
            setBackgroundColor(0xFF101827.toInt())
        }
        val title = TextView(this).apply {
            text = "JARVIS"
            textSize = 34f
            gravity = Gravity.CENTER
            setTextColor(0xFF63D8FF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "ALWAYS-READY VOICE ASSISTANT"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8C7D9.toInt())
            setPadding(0, 4, 0, 24)
        }
        status = TextView(this).apply {
            text = "Standby is OFF. Tap START once, then say Hey Jarvis."
            textSize = 17f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 24, 12, 24)
        }
        val info = TextView(this).apply {
            text = "Start કર્યા પછી Home Screen અને Lock Screen પર wake phrase સાંભળવાનો પ્રયાસ કરશે. ચાલુ હોય ત્યારે ઉપર persistent microphone notification દેખાશે."
            textSize = 14f
            setTextColor(0xFFB8C7D9.toInt())
            setPadding(12, 8, 12, 24)
        }
        val start = Button(this).apply {
            text = "START JARVIS STANDBY"
            setOnClickListener { requestMicAndStart() }
        }
        val stop = Button(this).apply {
            text = "STOP LISTENING"
            setOnClickListener {
                startService(Intent(this@MainActivity, JarvisWakeService::class.java).apply {
                    action = JarvisWakeService.ACTION_STOP
                })
                status.text = "JARVIS Standby બંધ છે."
            }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(info)
        root.addView(start, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(stop, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        setContentView(root)
    }

    private fun requestMicAndStart() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), micRequest)
            return
        }
        startStandbyService()
    }

    private fun startStandbyService() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), notificationRequest)
            return
        }
        val intent = Intent(this, JarvisWakeService::class.java).apply {
            action = JarvisWakeService.ACTION_START
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
        status.text = "JARVIS Standby શરૂ થયું. કહો: Hey Jarvis."
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == micRequest) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startStandbyService()
            } else status.text = "Microphone permission વગર JARVIS સાંભળી શકશે નહીં."
        } else if (requestCode == notificationRequest) {
            // Notification permission denial does not grant permission to hide the foreground-service notification.
            val intent = Intent(this, JarvisWakeService::class.java).apply { action = JarvisWakeService.ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent) else startService(intent)
            status.text = "JARVIS Standby શરૂ કરવાનો પ્રયાસ કર્યો."
        }
    }
}
