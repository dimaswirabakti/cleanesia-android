package com.cleanesia.feature.profile

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** True bila jaringan default saat ini punya akses internet. Cepat, tanpa I/O. */
internal fun isOnlineNow(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
    return manager.getNetworkCapabilities(manager.activeNetwork).hasInternet()
}

/**
 * Status daring/luring yang terus diperbarui. Nilai pertama diambil dari jaringan aktif,
 * lalu mengikuti perubahan jaringan default. Callback dilepas saat flow berhenti dikumpulkan.
 */
internal fun observeOnline(context: Context): Flow<Boolean> = callbackFlow {
    val manager = context.getSystemService(ConnectivityManager::class.java)
    if (manager == null) {
        trySend(false)
        awaitClose()
        return@callbackFlow
    }
    trySend(manager.getNetworkCapabilities(manager.activeNetwork).hasInternet())

    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            trySend(capabilities.hasInternet())
        }

        override fun onLost(network: Network) {
            trySend(false)
        }
    }
    manager.registerDefaultNetworkCallback(callback)
    awaitClose { manager.unregisterNetworkCallback(callback) }
}.distinctUntilChanged()

private fun NetworkCapabilities?.hasInternet(): Boolean =
    this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
