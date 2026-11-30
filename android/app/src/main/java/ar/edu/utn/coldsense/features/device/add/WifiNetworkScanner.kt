package ar.edu.utn.coldsense.features.device.add

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class WifiScanResult(
    val ssids: List<String>,
    val connectedSsid: String?
)

/**
 * Escanea redes visibles mientras la pantalla de alta está en primer plano.
 * Android exige permiso de ubicación y que el servicio de ubicación esté activo
 * para entregar los resultados del escaneo.
 */
class WifiNetworkScanner {

    suspend fun buscarRedes(context: Context): WifiScanResult {
        val appContext = context.applicationContext
        val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: throw IllegalStateException("Wi-Fi no está disponible en este dispositivo.")

        return withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val receiverRegistrado = AtomicBoolean(false)

                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(context: Context, intent: Intent) {
                        if (intent.action != WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) return
                        terminarRecepcion(appContext, this, receiverRegistrado)
                        if (continuation.isActive) {
                            try {
                                continuation.resume(leerResultados(appContext, wifiManager))
                            } catch (error: Exception) {
                                continuation.resumeWithException(error)
                            }
                        }
                    }
                }

                fun desregistrar() {
                    terminarRecepcion(appContext, receiver, receiverRegistrado)
                }

                try {
                    val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
                    // Se marca antes del registro para que la cancelación también
                    // cubra una respuesta recibida inmediatamente.
                    receiverRegistrado.set(true)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                    } else {
                        @Suppress("DEPRECATION")
                        appContext.registerReceiver(receiver, filter)
                    }
                    continuation.invokeOnCancellation { desregistrar() }

                    // Puede devolver false si Android limita la frecuencia; en ese
                    // caso mostramos los últimos resultados disponibles.
                    @Suppress("DEPRECATION")
                    val scanIniciado = wifiManager.startScan()
                    if (!scanIniciado) {
                        desregistrar()
                        if (continuation.isActive) {
                            continuation.resume(leerResultados(appContext, wifiManager))
                        }
                    }
                } catch (error: Exception) {
                    desregistrar()
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
            }
        } ?: leerResultados(appContext, wifiManager)
    }

    private fun leerResultados(context: Context, wifiManager: WifiManager): WifiScanResult {
        @Suppress("DEPRECATION")
        val resultados = wifiManager.scanResults
            .sortedByDescending { it.level }
            .map { it.SSID }
            .filter { it.isNotBlank() && it != UNKNOWN_SSID }

        val conectada = ssidConectado(context, wifiManager)
        val redes = (resultados + listOfNotNull(conectada)).distinct()
        return WifiScanResult(ssids = redes, connectedSsid = conectada)
    }

    private fun ssidConectado(context: Context, wifiManager: WifiManager): String? {
        val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val connectivityManager =
                context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = connectivityManager?.activeNetwork
            connectivityManager?.getNetworkCapabilities(network)?.transportInfo as? WifiInfo
        } else {
            @Suppress("DEPRECATION")
            wifiManager.connectionInfo
        }

        val ssid = wifiInfo?.ssid
            ?.removeSurrounding("\"")
            ?.takeIf { it.isNotBlank() && it != UNKNOWN_SSID }
        return ssid
    }

    private fun terminarRecepcion(
        context: Context,
        receiver: BroadcastReceiver,
        receiverRegistrado: AtomicBoolean
    ) {
        if (receiverRegistrado.compareAndSet(true, false)) {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private companion object {
        const val TIMEOUT_MS = 12_000L
        const val UNKNOWN_SSID = "<unknown ssid>"
    }
}
