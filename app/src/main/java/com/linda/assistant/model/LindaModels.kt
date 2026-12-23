package com.linda.assistant.model

import java.util.concurrent.atomic.AtomicLong

enum class LindaState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    HAPPY
}

// La lista del chat exige ids únicos; la hora en milisegundos podía repetirse
private val nextMessageId = AtomicLong()

data class ChatMessage(
    val id: Long = nextMessageId.getAndIncrement(),
    val text: String,
    val isUser: Boolean,
    val state: LindaState = LindaState.IDLE
)
