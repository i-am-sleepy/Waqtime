package com.github.meypod.al_azan.main.home.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The current time, refreshed once per second while the screen is visible (and paused while it is not),
 * so countdowns, progress bars and the highlighted period keep moving without reopening the app.
 */
@Composable
fun rememberTickingNow(): State<Instant> {
    val state = remember { mutableStateOf(Clock.System.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Clock.System.now()
                state.value = now
                delay(1000L - now.toEpochMilliseconds() % 1000L)
            }
        }
    }
    return state
}
