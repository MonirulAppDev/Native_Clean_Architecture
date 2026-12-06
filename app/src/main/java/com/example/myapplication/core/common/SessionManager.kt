// [Phase 2 - Step 3] Added SessionManager to broadcast session expiration / logout events reactively to UI & Navigation
package com.example.myapplication.core.common

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface SessionEvent {
    data object SessionExpired : SessionEvent
}

@Singleton
class SessionManager @Inject constructor() {

    private val _sessionEvents = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 1)
    val sessionEvents: SharedFlow<SessionEvent> = _sessionEvents.asSharedFlow()

    fun notifySessionExpired() {
        _sessionEvents.tryEmit(SessionEvent.SessionExpired)
    }
}
