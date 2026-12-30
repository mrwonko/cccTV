package de.stefanmedack.ccctv.model

sealed class UpdateState {
    object Idle : UpdateState()
    data class Running(val done: Int = 0, val total: Int = 0) : UpdateState()
    object Finished : UpdateState()
    data class Failed(val cause: Throwable) : UpdateState()
}
