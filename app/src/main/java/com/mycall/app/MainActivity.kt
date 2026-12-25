package com.mycall.app

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton

class MainActivity : AppCompatActivity() {
    private val engine = AudioEngine()

    private val microphonePermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            toggleEngine()
        } else {
            findViewById<TextView>(R.id.statusText).text = "Microphone permission denied"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val button = findViewById<MaterialButton>(R.id.startButton)
        val status = findViewById<TextView>(R.id.statusText)
        val voiceGroup = findViewById<RadioGroup>(R.id.voiceGroup)

        voiceGroup.setOnCheckedChangeListener { _, checkedId ->
            val preset = when (checkedId) {
                R.id.deepVoice -> VoicePreset.DEEP
                R.id.warmVoice -> VoicePreset.WARM
                R.id.youngVoice -> VoicePreset.YOUNG
                R.id.robotVoice -> VoicePreset.ROBOT
                else -> VoicePreset.DEEP
            }
            engine.setPreset(preset)
        }

        button.setOnClickListener {
            if (engine.isRunning()) {
                engine.stop()
                button.text = "Start Voice Preview"
                status.text = "Microphone stopped"
            } else if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                toggleEngine()
            } else {
                microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun toggleEngine() {
        val button = findViewById<MaterialButton>(R.id.startButton)
        val status = findViewById<TextView>(R.id.statusText)
        val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        audioManager.isSpeakerphoneOn = false

        engine.start { message ->
            runOnUiThread {
                button.text = "Start Voice Preview"
                status.text = message
            }
        }
        button.text = "Stop Voice Preview"
        status.text = "Voice preview active"
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
    }
}
