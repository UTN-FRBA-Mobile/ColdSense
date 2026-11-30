package ar.edu.utn.coldsense.features.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.utn.coldsense.model.Heladera
import ar.edu.utn.coldsense.network.ApiClient
import ar.edu.utn.coldsense.network.HeladeraService
import ar.edu.utn.coldsense.network.NotificacionService
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val heladeraService: HeladeraService = ApiClient.heladeraService,
    private val notificacionService: NotificacionService = ApiClient.notificacionService
): ViewModel() {

    // Si hay notificaciones sin leer (puntito en la campanita)
    private val _hayNoLeidas = MutableStateFlow(false)
    val hayNoLeidas = _hayNoLeidas.asStateFlow()

    // Lista de heladeras
    private val _heladeras = MutableStateFlow<List<Heladera>>(emptyList())
    val heladeras = _heladeras.asStateFlow()

    // Si ya respondió el servidor al menos una vez (para no mostrar "no tenés heladeras" antes de saberlo)
    private val _cargadas = MutableStateFlow(false)
    val cargadas = _cargadas.asStateFlow()

    // Estado de carga
    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    // Estado de error
    private val _isError = MutableStateFlow(false)
    val isError = _isError.asStateFlow()

    // Si el usuario tocó Reintentar y todavía no volvió la respuesta (el botón muestra que está cargando)
    private val _reintentando = MutableStateFlow(false)
    val reintentando = _reintentando.asStateFlow()

    // Evita pedir la lista dos veces al mismo tiempo (ej: al volver a la app y por una alerta)
    @Volatile
    private var cargando = false

    /**
     * Botón Reintentar del cartel de error. Si ya hay un pedido en curso no se manda otro:
     * el botón queda cargando hasta que ese termine.
     */
    fun reintentar() {
        _reintentando.value = true
        loadHeladeras()
    }

    /**
     * Pide las heladeras. Se llama cada 3 segundos mientras se ve el Home y cuando llega una alerta.
     * El spinner se muestra solo hasta la primera respuesta; después la lista (o el cartel de
     * "no tenés heladeras") se actualiza sin taparla.
     */
    fun loadHeladeras() {

        // Evito múltiples solicitudes simultáneas
        if (cargando)
            return
        cargando = true
        // Solo hasta la primera respuesta: con 0 heladeras la lista sigue vacía y el spinner taparía el cartel
        _isLoading.value = !_cargadas.value

        viewModelScope.launch(Dispatchers.IO) {

            try {
                val response = heladeraService.getHeladeras()
                _heladeras.value = response
                _cargadas.value = true
                // El error se va solo cuando vuelve a responder (así no parpadea en cada intento)
                _isError.value = false

            } catch (e: Exception) {
                _isError.value = true
                Log.e("HomeViewModel", "Error al cargar los datos de heladeras: ${e.message}")
            } finally {
                _isLoading.value = false
                _reintentando.value = false
                cargando = false
            }
        }
    }

    /** Se llama junto con loadHeladeras. Si falla no muestra error: es solo el puntito. */
    fun loadNotificaciones() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _hayNoLeidas.value = notificacionService.getNotificaciones().any { !it.leida }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error al cargar las notificaciones: ${e.message}")
            }
        }
    }

    /**
     * Registra este celular para recibir las alertas (push notifications). Firebase avisa en
     * ColdSenseMessagingService.onRegistered y de ahí se manda al backend. Se repite cada vez
     * que se abre el Home porque el backend guarda los celulares en memoria y los pierde al reiniciarse.
     */
    fun registrarParaAlertas() {
        FirebaseMessaging.getInstance().register()
            .addOnFailureListener { e -> Log.e("HomeViewModel", "No se pudo registrar en FCM: ${e.message}", e) }
    }
}

private suspend fun mockedServiceGetHeladeras(): List<Heladera> {

    delay(3000)

    return listOf(
        Heladera(
            id = 1,
            nombre = "Heladera Cocina",
            temperaturaActual = 4.2,
            temperaturaMinima = 2.0,
            temperaturaMaxima = 6.0
        ),
        Heladera(
            id = 2,
            nombre = "Freezer 1",
            temperaturaActual = -16.5,
            temperaturaMinima = -20.0,
            temperaturaMaxima = -18.0
        ),
        Heladera(
            id = 3,
            nombre = "Freezer 2",
            temperaturaActual = -16.5,
            temperaturaMinima = -20.0,
            temperaturaMaxima = -18.0
        ),
        Heladera(
            id = 4,
            nombre = "Freezer 3",
            temperaturaActual = -16.5,
            temperaturaMinima = -20.0,
            temperaturaMaxima = -18.0
        ),
        Heladera(
            id = 5,
            nombre = "Heladera Laboratorio",
            temperaturaActual = null,
            temperaturaMinima = 2.0,
            temperaturaMaxima = 8.0
        )
    )
}
