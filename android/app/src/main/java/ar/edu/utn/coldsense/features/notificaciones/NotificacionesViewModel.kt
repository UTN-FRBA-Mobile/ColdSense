package ar.edu.utn.coldsense.features.notificaciones

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.utn.coldsense.model.Notificacion
import ar.edu.utn.coldsense.network.ApiClient
import ar.edu.utn.coldsense.network.NotificacionService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificacionesViewModel(
    private val notificacionService: NotificacionService = ApiClient.notificacionService
) : ViewModel() {

    private val _notificaciones = MutableStateFlow<List<Notificacion>>(emptyList())
    val notificaciones = _notificaciones.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError = _isError.asStateFlow()

    // Invitación que se está aceptando o rechazando (para deshabilitar sus botones)
    private val _respondiendo = MutableStateFlow<Long?>(null)
    val respondiendo = _respondiendo.asStateFlow()

    private val _errorResponder = MutableStateFlow(false)
    val errorResponder = _errorResponder.asStateFlow()

    // Las que no estaban leídas al abrir la pantalla: siguen con el puntito mientras se ve,
    // aunque el backend ya las tenga como leídas
    private val _noLeidasAlAbrir = MutableStateFlow<Set<Long>>(emptySet())
    val noLeidasAlAbrir = _noLeidasAlAbrir.asStateFlow()

    private var marcoLeidas = false

    fun cargar() {
        viewModelScope.launch {
            try {
                val lista = notificacionService.getNotificaciones()
                _notificaciones.value = lista
                _isError.value = false

                // La primera vez que carga: lo que se ve queda leído (se apaga el puntito de la campanita)
                if (!marcoLeidas) {
                    marcoLeidas = true
                    _noLeidasAlAbrir.value = lista.filterNot { it.leida }.map { it.id }.toSet()
                    notificacionService.marcarLeidas()
                }
            } catch (e: Exception) {
                Log.e("NotificacionesViewModel", "No se pudieron cargar las notificaciones: ${e.message}", e)
                _isError.value = _notificaciones.value.isEmpty()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun aceptar(notificacion: Notificacion) = responder(notificacion, aceptar = true)

    fun rechazar(notificacion: Notificacion) = responder(notificacion, aceptar = false)

    fun cerrarErrorResponder() {
        _errorResponder.value = false
    }

    private fun responder(notificacion: Notificacion, aceptar: Boolean) {
        val invitacionId = notificacion.invitacionId ?: return
        if (_respondiendo.value != null) return
        _respondiendo.value = invitacionId

        viewModelScope.launch {
            try {
                if (aceptar) {
                    notificacionService.aceptarInvitacion(invitacionId)
                } else {
                    notificacionService.rechazarInvitacion(invitacionId)
                }
            } catch (e: Exception) {
                Log.e("NotificacionesViewModel", "No se pudo responder la invitación: ${e.message}", e)
                _errorResponder.value = true
            } finally {
                _respondiendo.value = null
                // Vuelvo a pedir la lista: la invitación ya no está pendiente
                cargar()
            }
        }
    }
}
