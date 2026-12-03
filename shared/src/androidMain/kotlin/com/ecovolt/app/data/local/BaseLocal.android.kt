package com.ecovolt.app.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.ecovolt.app.db.EcoVoltDb
import com.ecovolt.app.service.MonitorRed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.module.Module
import org.koin.dsl.module

// Piezas de Android para el modo sin conexión (M5): la base SQLite del teléfono y el monitor de red.
// La app las agrega a Koin junto con moduloCompartido (androidApp/EcoVoltApp.kt).
val moduloSinConexionAndroid: Module = module {
    single { EcoVoltDb(AndroidSqliteDriver(EcoVoltDb.Schema, get<Context>(), "ecovolt.db")) }
    single<MonitorRed> { AndroidMonitorRed(get()) }
}

// Escucha la red predeterminada del teléfono (Wi-Fi o datos)
class AndroidMonitorRed(context: Context) : MonitorRed {

    private val conectividad = context.getSystemService(ConnectivityManager::class.java)
    private val _conectado = MutableStateFlow(hayRed())
    override val conectado: StateFlow<Boolean> = _conectado.asStateFlow()

    init {
        conectividad.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capacidades: NetworkCapabilities) {
                _conectado.value = capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }

            override fun onLost(network: Network) {
                _conectado.value = false
            }
        })
    }

    private fun hayRed(): Boolean {
        val red = conectividad.activeNetwork ?: return false
        return conectividad.getNetworkCapabilities(red)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }
}
