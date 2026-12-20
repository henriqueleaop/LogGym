package com.loggym.data.backup.auto

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import com.loggym.domain.backup.auto.DeviceConditions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** Só para explicar na tela o que está sendo aguardado; quem respeita as condições é o WorkManager. */
class DeviceConditionsMonitor @Inject constructor(@ApplicationContext private val context: Context) {
    private val network: Flow<NetworkCapabilities?> = callbackFlow {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        trySend(manager.getNetworkCapabilities(manager.activeNetwork))
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { trySend(capabilities) }
            override fun onLost(network: Network) { trySend(null) }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }
    private val charging: Flow<Boolean> = callbackFlow {
        fun plugged(intent: Intent?) = (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) { trySend(plugged(intent)) }
        }
        trySend(plugged(ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED)))
        awaitClose { context.unregisterReceiver(receiver) }
    }
    val conditions: Flow<DeviceConditions> = combine(network, charging) { capabilities, plugged ->
        DeviceConditions(capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true, plugged)
    }.distinctUntilChanged()
}
