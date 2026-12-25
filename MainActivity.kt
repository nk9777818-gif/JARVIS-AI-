package com.jarvis.ai

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.app.ActivityCompat
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var conversation: TextView
    private lateinit var status: TextView
    private lateinit var input: EditText
    private lateinit var tts: TextToSpeech
    private var recognizer: SpeechRecognizer? = null
    private val micRequest = 41
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        conversation = findViewById(R.id.conversation)
        status = findViewById(R.id.status)
        input = findViewById(R.id.input)
        tts = TextToSpeech(this, this)

        findViewById<Button>(R.id.micButton).setOnClickListener { startListening() }
        findViewById<Button>(R.id.sendButton).setOnClickListener { handleCommand(input.text.toString()) }
        status.text = "SYSTEM READY • ${Locale.getDefault().displayLanguage.uppercase(Locale.getDefault())}"
    }

    private fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech recognition is not available on this device. Please type your command.")
            return
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), micRequest)
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        status.text = "LISTENING..."
        recognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { status.text = "PROCESSING..." }
            override fun onError(error: Int) {
                status.text = "SYSTEM READY"
                reply("I couldn't understand that. Please try again or type your command.")
            }
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                input.setText(spoken)
                handleCommand(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(intent)
    }

    private fun handleCommand(raw: String) {
        val command = raw.trim()
        if (command.isBlank()) return
        conversation.append("\n\nYOU: $command")
        input.text.clear()
        val lower = command.lowercase(Locale.ROOT)
        when {
            lower.contains("open youtube") || lower.contains("यूट्यूब खोल") -> {
                openUrl("https://www.youtube.com")
                reply("Opening YouTube.")
            }
            lower.contains("open google") || lower.contains("गूगल खोल") -> {
                openUrl("https://www.google.com")
                reply("Opening Google.")
            }
            lower.contains("open settings") || lower.contains("सेटिंग खोल") -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                reply("Opening phone settings.")
            }
            lower.contains("search ") || lower.contains("सर्च ") || lower.contains("खोजो") -> {
                val query = command.replace(Regex("(?i)^search\\s*"), "")
                    .replace(Regex("(?i)^सर्च\\s*"), "").trim()
                openUrl("https://www.google.com/search?q=" + Uri.encode(if (query.isBlank()) command else query))
                reply("Searching the web.")
            }
            lower.contains("hello") || lower.contains("hi") || lower.contains("नमस्ते") || lower.contains("हेलो") -> {
                reply("Hello. I am JARVIS AI. You can ask me to open Google, open YouTube, open settings, or search the web.")
            }
            lower.contains("time") || lower.contains("समय") -> {
                val now = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date())
                reply("The time is $now.")
            }
            else -> reply("I heard you: $command. Basic phone commands are active. Online AI conversation and more phone controls will be added in the next build.")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            reply("I couldn't open that link.")
        }
    }

    private fun reply(message: String) {
        conversation.append("\nJARVIS: $message")
        status.text = "SYSTEM READY"
        if (ttsReady) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onInit(result: Int) {
        ttsReady = result == TextToSpeech.SUCCESS
        if (ttsReady) tts.language = Locale.getDefault()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == micRequest && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else if (requestCode == micRequest) {
            reply("Microphone permission was not granted. You can still type commands.")
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        if (::tts.isInitialized) tts.shutdown()
        super.onDestroy()
    }
}
