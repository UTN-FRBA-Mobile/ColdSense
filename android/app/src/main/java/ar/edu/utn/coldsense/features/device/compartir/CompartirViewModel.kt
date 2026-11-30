package ar.edu.utn.coldsense.features.device.compartir

import android.util.Log
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.model.InvitacionRequest
import ar.edu.utn.coldsense.network.ApiClient
import ar.edu.utn.coldsense.network.HeladeraService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class CompartirUiState(
    val enviando: Boolean = false,
    @StringRes val error: Int? = null,
    // Email al que se le mandó la última invitación (para el mensaje de éxito)
    val enviadaA: String? = null
)

class CompartirViewModel(
    private val heladeraService: HeladeraService = ApiClient.heladeraService
) : ViewModel() {

    private val _uiState = MutableStateFlow(CompartirUiState())
    val uiState = _uiState.asStateFlow()

    /** Manda la invitación. El backend valida que exista un usuario con ese email. */
    fun invitar(heladeraId: Long, email: String) {
        if (_uiState.value.enviando) return

        val normalizado = email.trim()
        if (!Patterns.EMAIL_ADDRESS.matcher(normalizado).matches()) {
            _uiState.update { it.copy(error = R.string.compartir_error_email_invalido, enviadaA = null) }
            return
        }

        _uiState.update { it.copy(enviando = true, error = null, enviadaA = null) }

        viewModelScope.launch {
            try {
                heladeraService.invitar(heladeraId, InvitacionRequest(normalizado))
                _uiState.update { it.copy(enviando = false, enviadaA = normalizado) }
            } catch (e: HttpException) {
                val error = when (e.code()) {
                    422 -> R.string.compartir_error_no_existe
                    400 -> R.string.compartir_error_vos_mismo
                    409 -> R.string.compartir_error_ya_tiene
                    else -> R.string.compartir_error_generico
                }
                _uiState.update { it.copy(enviando = false, error = error) }
            } catch (e: Exception) {
                Log.e("CompartirViewModel", "No se pudo enviar la invitación: ${e.message}", e)
                _uiState.update { it.copy(enviando = false, error = R.string.compartir_error_generico) }
            }
        }
    }

    /** Al escribir otro email se borran los mensajes del intento anterior. */
    fun limpiarMensajes() {
        _uiState.update { it.copy(error = null, enviadaA = null) }
    }
}
