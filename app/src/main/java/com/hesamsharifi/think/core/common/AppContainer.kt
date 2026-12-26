package com.hesamsharifi.think.core.common

import android.content.Context
import com.hesamsharifi.think.core.audio.ThinkSoundPlayer
import com.hesamsharifi.think.core.haptics.ThinkHaptics
import com.hesamsharifi.think.core.timing.MonotonicClock
import com.hesamsharifi.think.data.datastore.ThinkPreferencesRepository
import com.hesamsharifi.think.domain.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Lightweight manual dependency container for the offline Think app.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val containerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val preferencesRepository = ThinkPreferencesRepository(appContext)
    val clock: MonotonicClock = MonotonicClock.System

    val settingsFlow: StateFlow<AppSettings> = preferencesRepository.settingsFlow.stateIn(
        scope = containerScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings()
    )

    val soundPlayer = ThinkSoundPlayer(
        isEnabledProvider = { settingsFlow.value.soundEnabled }
    )

    val haptics = ThinkHaptics(
        context = appContext,
        isEnabledProvider = { settingsFlow.value.vibrationEnabled }
    )
}
