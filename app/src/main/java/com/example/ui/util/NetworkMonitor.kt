package com.example.ui.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NetworkConnectionState {
    ONLINE,
    OFFLINE,
    RECONNECTED
}

/**
 * Zero-polling connectivity monitor engineered for weak 3G/4G signal drops in Pakistan.
 * Emits OFFLINE when signal drops, RECONNECTED for 3.5 seconds when signal returns (and
 * invokes [onReconnected] so Firestore & live routing automatically re-sync), then ONLINE.
 */
@Composable
fun rememberNetworkConnectionState(
    onReconnected: () -> Unit = {}
): State<NetworkConnectionState> {
    val context = LocalContext.current
    val state = remember {
        mutableStateOf(
            if (checkNetworkNow(context)) NetworkConnectionState.ONLINE else NetworkConnectionState.OFFLINE
        )
    }
    val latestCallback = remember { mutableStateOf(onReconnected) }
    latestCallback.value = onReconnected

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            state.value = NetworkConnectionState.ONLINE
            return@DisposableEffect onDispose {}
        }

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        var reconnectedResetJob: Job? = null
        var offlineConfirmJob: Job? = null
        var wasOffline = state.value == NetworkConnectionState.OFFLINE

        fun handleOnline() {
            offlineConfirmJob?.cancel()
            if (wasOffline) {
                wasOffline = false
                state.value = NetworkConnectionState.RECONNECTED
                latestCallback.value.invoke()
                reconnectedResetJob?.cancel()
                reconnectedResetJob = scope.launch {
                    delay(3_500L)
                    if (state.value == NetworkConnectionState.RECONNECTED) {
                        state.value = NetworkConnectionState.ONLINE
                    }
                }
            } else if (state.value == NetworkConnectionState.OFFLINE) {
                state.value = NetworkConnectionState.ONLINE
            }
        }

        fun handlePossibleOffline() {
            // Brief 1200ms grace period avoids flicker when phone switches Wi-Fi <-> 3G/4G tower
            offlineConfirmJob?.cancel()
            offlineConfirmJob = scope.launch {
                delay(1_200L)
                if (!checkNetworkNow(context)) {
                    wasOffline = true
                    reconnectedResetJob?.cancel()
                    state.value = NetworkConnectionState.OFFLINE
                }
            }
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                scope.launch { handleOnline() }
            }

            override fun onLost(network: Network) {
                scope.launch { handlePossibleOffline() }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                scope.launch {
                    if (hasInternet) handleOnline() else handlePossibleOffline()
                }
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        runCatching { cm.registerNetworkCallback(request, callback) }
            .onFailure {
                // Fallback for older OEM ROMs that disallow NetworkRequest callbacks
                state.value = NetworkConnectionState.ONLINE
            }

        onDispose {
            offlineConfirmJob?.cancel()
            reconnectedResetJob?.cancel()
            runCatching { cm.unregisterNetworkCallback(callback) }
            scope.coroutineContext[Job]?.cancel()
        }
    }

    return state
}

/**
 * Convenience wrapper returning true when ONLINE or just RECONNECTED.
 */
@Composable
fun rememberIsNetworkConnected(): State<Boolean> {
    val conn = rememberNetworkConnectionState()
    return remember(conn.value) {
        mutableStateOf(conn.value != NetworkConnectionState.OFFLINE)
    }
}

fun checkNetworkNow(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
    val active = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(active) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
