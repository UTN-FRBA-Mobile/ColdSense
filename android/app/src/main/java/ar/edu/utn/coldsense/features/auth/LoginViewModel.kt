package ar.edu.utn.coldsense.features.auth

import android.util.Patterns
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import ar.edu.utn.coldsense.data.auth.AuthCredentials
import ar.edu.utn.coldsense.data.auth.AuthResult
import ar.edu.utn.coldsense.data.auth.AuthService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import androidx.annotation.StringRes
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.data.auth.AuthError

data class LoginUiState(
    val isLoading: Boolean = false,
    @StringRes val errorMessage: Int? = null,
    val isAuthenticated: Boolean = false,
    // Hay sesión abierta pero falta poner la huella para entrar
    val huellaPendiente: Boolean = false,
    // Mensaje del sistema cuando la huella falla (ej: demasiados intentos)
    val errorHuella: String? = null
)

class LoginViewModel(
    private val authService: AuthService,
    requiereHuella: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(
            isAuthenticated = authService.isSignedIn,
            huellaPendiente = authService.isSignedIn && requiereHuella
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {
        submit(email, password, isRegistration = false)
    }

    fun register(email: String, password: String) {
        submit(email, password, isRegistration = true)
    }

    fun signInWithGoogle(getIdToken: suspend () -> String?) {
        executeAuth {
            val idToken = getIdToken() ?: return@executeAuth null
            authService.signInWithGoogle(idToken)
        }
    }

    fun huellaAceptada() {
        _uiState.update { it.copy(huellaPendiente = false, errorHuella = null) }
    }

    fun huellaFallida(mensaje: CharSequence?) {
        _uiState.update { it.copy(errorHuella = mensaje?.toString()) }
    }

    /** Cierra la sesión guardada para entrar con otro usuario (o con la contraseña). */
    fun usarOtraCuenta() {
        viewModelScope.launch {
            authService.signOut()
            _uiState.update { LoginUiState() }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun submit(email: String, password: String, isRegistration: Boolean) {
        if (_uiState.value.isLoading) return

        val normalizedEmail = email.trim()
        val validationError = when {
            normalizedEmail.isBlank() || password.isBlank() ->
                R.string.login_error_completar_campos
            !Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches() ->
                R.string.login_error_email_invalido
            isRegistration && password.length < 6 ->
                R.string.login_error_contrasena_corta
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        executeAuth {
            val credentials = AuthCredentials(
                email = normalizedEmail,
                password = password
            )
            if (isRegistration) {
                authService.register(credentials)
            } else {
                authService.login(credentials)
            }
        }
    }

    private fun executeAuth(action: suspend () -> AuthResult?) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val result = try {
                action()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: GetCredentialException) {
                AuthResult.Failure(R.string.login_error_google)
            } catch (exception: AuthError) {
                AuthResult.Failure(exception.mensaje)
            } catch (exception: Exception) {
                AuthResult.Failure(R.string.login_error_generico)
            }

            _uiState.update {
                when (result) {
                    null -> it.copy(isLoading = false, errorMessage = null)
                    AuthResult.Success -> it.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        errorMessage = null
                    )

                    is AuthResult.Failure -> it.copy(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }
}

class LoginViewModelFactory(
    private val authService: AuthService,
    private val requiereHuella: Boolean
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (!modelClass.isAssignableFrom(LoginViewModel::class.java)) {
            throw IllegalArgumentException("ViewModel no soportado: ${modelClass.name}")
        }
        return LoginViewModel(authService, requiereHuella) as T
    }
}
