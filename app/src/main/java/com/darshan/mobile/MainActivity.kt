package com.darshan.mobile

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.security.SecureRandom

class MainActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var code: TextView
    private val screenCaptureRequest = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 48, 36, 36)
        }

        val title = TextView(this).apply {
            text = "DARSHAN MOBILE"
            textSize = 26f
        }
        status = TextView(this).apply {
            text = "Status: Not connected"
            textSize = 18f
            setPadding(0, 28, 0, 18)
        }
        code = TextView(this).apply {
            text = "Pairing code: —"
            textSize = 22f
            setPadding(0, 12, 0, 24)
        }

        val generate = Button(this).apply {
            text = "Generate pairing code"
            setOnClickListener {
                val pin = (100000 + SecureRandom().nextInt(900000)).toString()
                code.text = "Pairing code: $pin"
                status.text = "Status: Waiting for secure pairing"
            }
        }
        val share = Button(this).apply {
            text = "Allow screen sharing"
            setOnClickListener { requestScreenCaptureConsent() }
        }
        val disconnect = Button(this).apply {
            text = "Disconnect"
            setOnClickListener {
                status.text = "Status: Disconnected"
                Toast.makeText(this@MainActivity, "Disconnected", Toast.LENGTH_SHORT).show()
            }
        }

        root.addView(title)
        root.addView(status)
        root.addView(code)
        root.addView(generate)
        root.addView(share)
        root.addView(disconnect)
        setContentView(root)
    }

    private fun requestScreenCaptureConsent() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), screenCaptureRequest)
    }

    @Deprecated("Deprecated by Android; retained for simple Activity result handling.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == screenCaptureRequest) {
            if (resultCode == Activity.RESULT_OK && data != null) {
                status.text = "Status: Screen sharing permission granted (session not started)"
                Toast.makeText(this, "Permission granted. Secure streaming server is the next phase.", Toast.LENGTH_LONG).show()
            } else {
                status.text = "Status: Screen sharing permission denied"
            }
        }
    }
}
