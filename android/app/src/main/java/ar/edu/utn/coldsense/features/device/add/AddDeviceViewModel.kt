package ar.edu.utn.coldsense.features.device.add

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.utn.coldsense.features.device.ValidacionParametros
import ar.edu.utn.coldsense.features.device.validarParametros
import ar.edu.utn.coldsense.model.HeladeraRequest
import ar.edu.utn.coldsense.network.ApiClient
import ar.edu.utn.coldsense.network.HeladeraService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import androidx.annotation.StringRes
import ar.edu.utn.coldsense.R

class AddDeviceViewModel(
    private val heladeraService: HeladeraService = ApiClient.heladeraService
) : ViewModel() {

    private val wifiNetworkScanner = WifiNetworkScanner()

    // Campos del formulario (se guardan como texto, tal cual los escribe el usuario)
    private val _nombre = MutableStateFlow("")
    val nombre = _nombre.asStateFlow()

    private val _ssidWifi = MutableStateFlow("")
    val ssidWifi = _ssidWifi.asStateFlow()

    private val _claveWifi = MutableStateFlow("")
    val claveWifi = _claveWifi.asStateFlow()

    private val _redesWifi = MutableStateFlow<List<String>>(emptyList())
    val redesWifi = _redesWifi.asStateFlow()

    private val _isScanningWifi = MutableStateFlow(false)
    val isScanningWifi = _isScanningWifi.asStateFlow()

    private val _wifiScanMessage = MutableStateFlow<Int?>(null)
    val wifiScanMessage = _wifiScanMessage.asStateFlow()

    private val _temperaturaMinima = MutableStateFlow("")
    val temperaturaMinima = _temperaturaMinima.asStateFlow()

    private val _temperaturaMaxima = MutableStateFlow("")
    val temperaturaMaxima = _temperaturaMaxima.asStateFlow()

    private val _intervalo = MutableStateFlow(INTERVALO_DEFAULT.toString())
    val intervalo = _intervalo.asStateFlow()

    // Error de validación del formulario (null = formulario válido)
    private val _validationError = MutableStateFlow<Int?>(null)
    val validationError = _validationError.asStateFlow()

    // Estado de guardado
    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    // Mensaje de error del servidor (null = sin error)
    private val _errorMessage = MutableStateFlow<Int?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    // Pasa a true cuando se creó, para que la pantalla vuelva atrás
    private val _isCreated = MutableStateFlow(false)
    val isCreated = _isCreated.asStateFlow()

    fun onNombreChange(valor: String) {
        _nombre.value = valor
        _validationError.value = null
    }

    fun onSsidWifiChange(valor: String) {
        _ssidWifi.value = valor
        _validationError.value = null
        _wifiScanMessage.value = null
    }

    fun onClaveWifiChange(valor: String) {
        _claveWifi.value = valor
        _validationError.value = null
    }

    fun onWifiPermissionDenied() {
        _wifiScanMessage.value = R.string.wifi_permiso_denegado
    }

    fun buscarRedesWifi(context: Context) {
        if (_isScanningWifi.value) return

        _isScanningWifi.value = true
        _wifiScanMessage.value = null
        viewModelScope.launch {
            try {
                val resultado = wifiNetworkScanner.buscarRedes(context)
                _redesWifi.value = resultado.ssids
                if (_ssidWifi.value.isBlank() && resultado.connectedSsid != null) {
                    _ssidWifi.value = resultado.connectedSsid
                }
                if (resultado.ssids.isEmpty()) {
                    _wifiScanMessage.value = R.string.wifi_sin_redes
                }
            } catch (error: SecurityException) {
                _wifiScanMessage.value = R.string.wifi_permiso_denegado
                Log.w(TAG, "No se pudieron leer las redes Wi-Fi por falta de permisos.", error)
            } catch (error: Exception) {
                _wifiScanMessage.value = R.string.wifi_error_escaneo
                Log.e(TAG, "Error al escanear redes Wi-Fi: ${error.message}", error)
            } finally {
                _isScanningWifi.value = false
            }
        }
    }

    fun onTemperaturaMinimaChange(valor: String) {
        _temperaturaMinima.value = valor
        _validationError.value = null
    }

    fun onTemperaturaMaximaChange(valor: String) {
        _temperaturaMaxima.value = valor
        _validationError.value = null
    }

    fun onIntervaloChange(valor: String) {
        _intervalo.value = valor
        _validationError.value = null
    }

    /**
     * @param numeroSerie Sensor encontrado en la búsqueda que se vincula a la heladera nueva.
     */
    fun guardar(numeroSerie: String) {

        // Evito múltiples solicitudes simultáneas
        if (_isSaving.value)
            return

        val resultado = validarNuevaHeladera(
            nombre = _nombre.value,
            temperaturaMinima = _temperaturaMinima.value,
            temperaturaMaxima = _temperaturaMaxima.value,
            intervalo = _intervalo.value,
            ssidWifi = _ssidWifi.value,
            claveWifi = _claveWifi.value
        )

        when (resultado) {
            is ValidacionHeladera.Error -> _validationError.value = resultado.mensaje
            is ValidacionHeladera.Ok -> crear(resultado.request.copy(numeroSerie = numeroSerie))
        }
    }

    private fun crear(request: HeladeraRequest) {
        _isSaving.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                heladeraService.crearHeladera(request)
                _isCreated.value = true

            } catch (e: Exception) {
                _errorMessage.value = R.string.agregar_error
                Log.e(TAG, "Error al crear la heladera: ${e.message}", e)
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    companion object {
        private const val TAG = "AddDeviceViewModel"
        const val INTERVALO_DEFAULT = 10
    }
}

/**
 * Resultado de validar el formulario de alta de una heladera.
 */
sealed interface ValidacionHeladera {
    data class Ok(val request: HeladeraRequest) : ValidacionHeladera
    data class Error(@StringRes val mensaje: Int) : ValidacionHeladera
}

/**
 * Valida los campos del formulario (como texto) y, si son correctos,
 * arma el request para el servidor. Los límites y el intervalo se validan con validarParametros.
 */
fun validarNuevaHeladera(
    nombre: String,
    temperaturaMinima: String,
    temperaturaMaxima: String,
    intervalo: String,
    ssidWifi: String,
    claveWifi: String
): ValidacionHeladera {

    if (nombre.isBlank()) {
        return ValidacionHeladera.Error(R.string.validacion_nombre_vacio)
    }

    if (ssidWifi.isBlank()) {
        return ValidacionHeladera.Error(R.string.validacion_ssid_wifi)
    }

    if (claveWifi.isBlank()) {
        return ValidacionHeladera.Error(R.string.validacion_clave_wifi)
    }

    return when (val parametros = validarParametros(temperaturaMinima, temperaturaMaxima, intervalo)) {
        is ValidacionParametros.Error -> ValidacionHeladera.Error(parametros.mensaje)
        is ValidacionParametros.Ok -> ValidacionHeladera.Ok(
            HeladeraRequest(
                nombre = nombre.trim(),
                temperaturaMinima = parametros.request.temperaturaMinima,
                temperaturaMaxima = parametros.request.temperaturaMaxima,
                intervaloLecturaMinutos = parametros.request.intervaloLecturaMinutos,
                ssidWifi = ssidWifi.trim(),
                claveWifi = claveWifi
            )
        )
    }
}
