package com.linda.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.linda.assistant.core.DeviceActions
import com.linda.assistant.core.GeminiClient
import com.linda.assistant.core.VoiceManager
import com.linda.assistant.data.LindaMemoryDb
import com.linda.assistant.data.LindaPrefs
import com.linda.assistant.model.ChatMessage
import com.linda.assistant.model.LindaState
import com.linda.assistant.ui.MainLindaScreen
import com.linda.assistant.ui.OnboardingScreen
import com.linda.assistant.ui.SettingsScreen
import com.linda.assistant.ui.theme.LindaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var prefs: LindaPrefs
    private lateinit var memoryDb: LindaMemoryDb
    private lateinit var deviceActions: DeviceActions
    private lateinit var geminiClient: GeminiClient
    private lateinit var voiceManager: VoiceManager

    private val micGrantedState = mutableStateOf(false)
    private val lindaState = mutableStateOf(LindaState.IDLE)
    private val rmsLevel = mutableStateOf(0f)
    private val messages = mutableStateListOf<ChatMessage>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        micGrantedState.value = result[Manifest.permission.RECORD_AUDIO] == true || hasMicPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = LindaPrefs(this)
        memoryDb = LindaMemoryDb(this)
        deviceActions = DeviceActions(this, memoryDb)
        geminiClient = GeminiClient(deviceActions)
        micGrantedState.value = hasMicPermission()

        messages.add(
            ChatMessage(
                text = "¿En qué te ayudo, Señor Moreno?",
                isUser = false,
                state = LindaState.IDLE
            )
        )

        voiceManager = VoiceManager(
            context = this,
            onRmsChanged = { runOnUiThread { rmsLevel.value = it } },
            onSpeechResult = { text -> runOnUiThread { sendToLinda(text) } },
            onSpeechError = { err ->
                runOnUiThread {
                    lindaState.value = LindaState.IDLE
                    messages.add(ChatMessage(text = err, isUser = false))
                }
            },
            onTtsStart = { runOnUiThread { lindaState.value = LindaState.SPEAKING } },
            onTtsDone = { runOnUiThread { lindaState.value = LindaState.IDLE } }
        )

        setContent {
            LindaTheme {
                var screen by remember {
                    mutableStateOf(if (prefs.onboardingCompleted) "main" else "onboarding")
                }

                when (screen) {
                    "onboarding" -> OnboardingScreen(
                        micGranted = micGrantedState.value,
                        onRequestMic = { requestAudioAndCamera() },
                        onOpenAssistantSettings = { openAssistantSettings() },
                        onOpenBatterySettings = { openBatteryOptimizationSettings() },
                        onFinish = {
                            prefs.onboardingCompleted = true
                            screen = "main"
                            if (prefs.voiceRepliesEnabled) {
                                voiceManager.speak("Listo, Señor Moreno. Ya estoy activa.")
                            }
                        }
                    )

                    "settings" -> SettingsScreen(
                        currentApiKey = prefs.apiKey,
                        currentModelId = prefs.modelId,
                        voiceEnabled = prefs.voiceRepliesEnabled,
                        onSave = { key, model, voice ->
                            prefs.apiKey = key
                            prefs.modelId = model.ifBlank { "gemini-3.5-flash-lite" }
                            prefs.voiceRepliesEnabled = voice
                            screen = "main"
                        },
                        onReopenGuide = { screen = "onboarding" },
                        onOpenBatterySettings = { openBatteryOptimizationSettings() },
                        onBack = { screen = "main" }
                    )

                    else -> MainLindaScreen(
                        state = lindaState.value,
                        rmsLevel = rmsLevel.value,
                        messages = messages,
                        onMicClick = {
                            if (!hasMicPermission()) {
                                requestAudioAndCamera()
                            } else {
                                lindaState.value = LindaState.LISTENING
                                voiceManager.startListening()
                            }
                        },
                        onSendText = { sendToLinda(it) },
                        onQuickChip = { chip -> handleQuickChip(chip) },
                        onOpenSettings = { screen = "settings" }
                    )
                }
            }
        }
    }

    private fun sendToLinda(text: String) {
        messages.add(ChatMessage(text = text, isUser = true))
        lindaState.value = LindaState.THINKING

        lifecycleScope.launch {
            val reply = geminiClient.sendMessage(
                apiKey = prefs.apiKey,
                modelId = prefs.modelId,
                userText = text
            )
            messages.add(ChatMessage(text = reply.text, isUser = false, state = reply.state))
            lindaState.value = reply.state
            if (prefs.voiceRepliesEnabled) {
                voiceManager.speak(reply.text)
            }
        }
    }

    private fun handleQuickChip(chip: String) {
        when (chip) {
            "alarmas" -> {
                try {
                    startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                    messages.add(ChatMessage(text = "No pude abrir el reloj del sistema.", isUser = false))
                }
            }
            "notas" -> {
                val notes = memoryDb.listNotes()
                val text = if (notes.isEmpty()) "Aún no tienes notas guardadas, Señor Moreno."
                else notes.joinToString("\n") { "• ${it.first}: ${it.second}" }
                messages.add(ChatMessage(text = text, isUser = false, state = LindaState.HAPPY))
            }
            "memoria" -> {
                val mems = memoryDb.listAllMemories()
                val text = if (mems.isEmpty()) "Mi memoria local está vacía por ahora, Señor Moreno."
                else mems.joinToString("\n") { "• ${it.first}: ${it.second}" }
                messages.add(ChatMessage(text = text, isUser = false, state = LindaState.HAPPY))
            }
        }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun requestAudioAndCamera() {
        permissionLauncher.launch(
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        )
    }

    private fun openAssistantSettings() {
        try {
            startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }

    private fun openBatteryOptimizationSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
            )
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    override fun onDestroy() {
        voiceManager.destroy()
        super.onDestroy()
    }
}
