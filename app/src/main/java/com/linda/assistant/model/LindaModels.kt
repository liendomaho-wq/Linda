package com.linda.assistant.model

enum class LindaState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    HAPPY
}

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val isUser: Boolean,
    val state: LindaState = LindaState.IDLE
)
