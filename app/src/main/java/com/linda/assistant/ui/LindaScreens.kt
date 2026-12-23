package com.linda.assistant.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.linda.assistant.R
import com.linda.assistant.model.ChatMessage
import com.linda.assistant.model.LindaState
import com.linda.assistant.ui.theme.*

@Composable
fun LindaAvatar(state: LindaState, rmsLevel: Float, sizeDp: Int = 240) {
    val infinite = rememberInfiniteTransition(label = "linda_breath")
    val breath by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "breath_scale"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "glow_pulse"
    )
    val activeScale = breath + (rmsLevel * 0.06f)
    val ringColor = when (state) {
        LindaState.LISTENING -> CyanAccent
        LindaState.THINKING -> CyanAccent
        LindaState.HAPPY -> EmeraldAccent
        else -> EmeraldAccent
    }
    val drawableRes = when (state) {
        LindaState.IDLE -> R.drawable.linda_idle
        LindaState.LISTENING -> R.drawable.linda_listening
        LindaState.THINKING -> R.drawable.linda_thinking
        LindaState.SPEAKING -> R.drawable.linda_speaking
        LindaState.HAPPY -> R.drawable.linda_happy
    }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size((sizeDp + 24).dp)) {
        Box(
            modifier = Modifier
                .size((sizeDp + 16).dp)
                .scale(if (state == LindaState.LISTENING || state == LindaState.SPEAKING) 1f + rmsLevel * 0.08f else 1f)
                .clip(CircleShape)
                .border(
                    width = 2.5.dp,
                    brush = Brush.sweepGradient(
                        listOf(ringColor.copy(alpha = glowPulse), Color.Transparent, EmeraldAccent.copy(alpha = 0.8f), ringColor.copy(alpha = glowPulse))
                    ),
                    shape = CircleShape
                )
        )
        Crossfade(targetState = drawableRes, animationSpec = tween(320), label = "linda_state_fade") { res ->
            Image(
                painter = painterResource(id = res),
                contentDescription = "Linda 3D",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .scale(activeScale)
                    .clip(CircleShape)
                    .border(1.5.dp, ringColor.copy(alpha = 0.6f), CircleShape)
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    micGranted: Boolean,
    onRequestMic: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Asistente IA • Guía de inicio",
            color = TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "¡Hola! Te guío",
            color = TextPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(Modifier.height(16.dp))
        LindaAvatar(
            state = if (micGranted) LindaState.HAPPY else LindaState.IDLE,
            rmsLevel = 0f,
            sizeDp = 190
        )
        Spacer(Modifier.height(20.dp))

        GuideCard(
            icon = Icons.Default.Mic,
            title = "Paso 1: Activa mi voz",
            subtitle = if (micGranted) "Micrófono listo para escucharte" else "Toca para permitir el micrófono",
            done = micGranted,
            accent = CyanAccent,
            onClick = onRequestMic
        )
        Spacer(Modifier.height(12.dp))
        GuideCard(
            icon = Icons.Default.NotificationsActive,
            title = "Paso 2: Asistente y batería",
            subtitle = "Configúrame como IA principal",
            done = false,
            accent = EmeraldAccent,
            onClick = onOpenAssistantSettings
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onOpenBatterySettings) {
            Text("Quitar ahorro de batería (recomendado)", color = CyanAccent, fontSize = 13.sp)
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MidnightBg)
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Listo, entrar a Linda", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
private fun GuideCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    done: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceGlass)
            .border(1.dp, (if (done) EmeraldAccent else accent).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            Text(subtitle, color = TextSecondary, fontSize = 13.sp)
        }
        if (done) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldAccent)
        } else {
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextSecondary)
        }
    }
}

@Composable
fun MainLindaScreen(
    state: LindaState,
    rmsLevel: Float,
    messages: List<ChatMessage>,
    onMicClick: () -> Unit,
    onSendText: (String) -> Unit,
    onQuickChip: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showTextField by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Linda", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(9.dp).clip(CircleShape).background(EmeraldAccent))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Ajustes", tint = TextPrimary)
            }
        }

        LindaAvatar(state = state, rmsLevel = rmsLevel, sizeDp = 210)
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Text(
                        text = msg.text,
                        color = if (msg.isUser) MidnightBg else TextPrimary,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (msg.isUser) EmeraldAccent else SurfaceCard)
                            .border(
                                1.dp,
                                if (msg.isUser) Color.Transparent else EmeraldAccent.copy(alpha = 0.25f),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickChip("Alarmas", Icons.Default.Alarm, Modifier.weight(1f)) { onQuickChip("alarmas") }
            QuickChip("Notas", Icons.Default.Description, Modifier.weight(1f)) { onQuickChip("notas") }
            QuickChip("Memoria", Icons.Default.Psychology, Modifier.weight(1f)) { onQuickChip("memoria") }
        }

        Spacer(Modifier.height(12.dp))
        if (showTextField) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Escríbele a Linda...", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldAccent,
                        unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendText(inputText.trim())
                            inputText = ""
                        }
                    }
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Enviar", tint = EmeraldAccent)
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
        ) {
            Spacer(Modifier.width(48.dp))
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(1f + rmsLevel * 0.14f)
                    .clip(CircleShape)
                    .background(if (state == LindaState.LISTENING) CyanAccent else EmeraldAccent)
                    .clickable { onMicClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state == LindaState.LISTENING) Icons.Default.GraphicEq else Icons.Default.Mic,
                    contentDescription = "Hablar con Linda",
                    tint = MidnightBg,
                    modifier = Modifier.size(34.dp)
                )
            }
            IconButton(
                onClick = { showTextField = !showTextField },
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SurfaceCard)
            ) {
                Icon(Icons.Default.Keyboard, contentDescription = "Teclado", tint = TextPrimary)
            }
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(SurfaceCard)
            .border(1.dp, EmeraldAccent.copy(alpha = 0.25f), RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = TextPrimary, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun SettingsScreen(
    currentApiKey: String,
    currentModelId: String,
    voiceEnabled: Boolean,
    onSave: (String, String, Boolean) -> Unit,
    onReopenGuide: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onBack: () -> Unit
) {
    var apiKey by remember { mutableStateOf(currentApiKey) }
    var modelId by remember { mutableStateOf(currentModelId) }
    var voice by remember { mutableStateOf(voiceEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = TextPrimary)
            }
            Text("Ajustes de Linda", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))

        Text("API Key de Google AI Studio", color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            singleLine = true,
            placeholder = { Text("AIza...", color = TextSecondary) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
        Spacer(Modifier.height(14.dp))

        Text("Modelo Gemini", color = TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = modelId,
            onValueChange = { modelId = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = EmeraldAccent,
                unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )
        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Responder en voz alta (TTS)", color = TextPrimary, modifier = Modifier.weight(1f))
            Switch(checked = voice, onCheckedChange = { voice = it })
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { onSave(apiKey, modelId, voice) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = MidnightBg)
        ) {
            Text("Guardar cambios", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onReopenGuide, modifier = Modifier.fillMaxWidth()) {
            Text("Volver a ver la Guía 3D", color = CyanAccent)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir ajustes de batería", color = TextSecondary)
        }
    }
}
