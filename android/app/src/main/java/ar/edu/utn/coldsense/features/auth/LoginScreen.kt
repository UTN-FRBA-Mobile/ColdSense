package ar.edu.utn.coldsense.features.auth

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import ar.edu.utn.coldsense.data.auth.crearAuthService
import ar.edu.utn.coldsense.features.home.HomeScreen
import androidx.compose.ui.res.stringResource
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.data.auth.AuthError
import ar.edu.utn.coldsense.data.auth.Huella
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.fragment.app.FragmentActivity

class LoginScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val context = LocalContext.current
        val appContext = context.applicationContext
        val credentialManager = remember(context) {
            CredentialManager.create(context)
        }
        val activity = LocalActivity.current as? FragmentActivity
        val factory = remember(appContext) {
            LoginViewModelFactory(crearAuthService(appContext), Huella.requerida(appContext))
        }
        val viewModel: LoginViewModel = viewModel(factory = factory)
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        // Con la huella activada, la sesión guardada no entra hasta que se pone la huella
        LaunchedEffect(state.isAuthenticated, state.huellaPendiente) {
            if (state.isAuthenticated && !state.huellaPendiente) {
                navigator?.replace(HomeScreen())
            }
        }

        if (state.huellaPendiente) {
            val titulo = stringResource(R.string.huella_titulo)
            val subtitulo = stringResource(R.string.huella_subtitulo)
            val cancelar = stringResource(R.string.huella_cancelar)
            val pedirHuella = {
                activity?.let {
                    Huella.autenticar(
                        activity = it,
                        titulo = titulo,
                        subtitulo = subtitulo,
                        cancelar = cancelar,
                        onExito = viewModel::huellaAceptada,
                        onError = viewModel::huellaFallida
                    )
                }
            }

            // Se pide apenas se abre la app; si la cancela, queda el botón para reintentar
            LaunchedEffect(Unit) { pedirHuella() }

            HuellaContent(
                error = state.errorHuella,
                onPedirHuella = { pedirHuella() },
                onOtraCuenta = {
                    Huella.cambiar(appContext, false)
                    viewModel.usarOtraCuenta()
                }
            )
            return
        }

        LoginContent(
            state = state,
            onLogin = viewModel::login,
            onRegister = viewModel::register,
            onGoogleSignIn = {
                viewModel.signInWithGoogle {
                    requestGoogleIdToken(context, credentialManager)
                }
            },
            onClearError = viewModel::clearError
        )
    }
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onClearError: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var isRegistering by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ColdSense",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = stringResource(if (isRegistering) R.string.login_subtitulo_registro else R.string.login_subtitulo),
            modifier = Modifier.padding(top = 8.dp, bottom = 28.dp)
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.login_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.login_contrasena)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            supportingText = if (isRegistering) {
                { Text(stringResource(R.string.login_contrasena_ayuda)) }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        state.errorMessage?.let { message ->
            Text(
                text = stringResource(message),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        Button(
            onClick = {
                if (isRegistering) onRegister(email, password) else onLogin(email, password)
            },
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(4.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text(stringResource(if (isRegistering) R.string.login_crear_cuenta else R.string.login_iniciar_sesion))
            }
        }

        Text(
            text = stringResource(R.string.login_separador),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )

        OutlinedButton(
            onClick = onGoogleSignIn,
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Text(stringResource(R.string.login_continuar_con_google))
        }

        TextButton(
            onClick = {
                isRegistering = !isRegistering
                onClearError()
            },
            enabled = !state.isLoading,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(
                stringResource(
                    if (isRegistering) R.string.login_ir_a_inicio_sesion
                    else R.string.login_ir_a_registro
                )
            )
        }
    }
}

/** Pantalla de bloqueo: hay una sesión guardada y se entra con la huella. */
@Composable
private fun HuellaContent(
    error: String?,
    onPedirHuella: () -> Unit,
    onOtraCuenta: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "ColdSense",
            style = MaterialTheme.typography.headlineLarge
        )

        Text(
            text = stringResource(R.string.huella_bloqueado),
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
        )

        Icon(
            imageVector = Icons.Default.Fingerprint,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp)
        )

        error?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        Button(
            onClick = onPedirHuella,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp)
        ) {
            Text(stringResource(R.string.huella_entrar))
        }

        TextButton(
            onClick = onOtraCuenta,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text(stringResource(R.string.huella_otra_cuenta))
        }
    }
}

private suspend fun requestGoogleIdToken(
    context: Context,
    credentialManager: CredentialManager
): String? {
    val clientIdResource = context.resources.getIdentifier(
        "default_web_client_id",
        "string",
        context.packageName
    )
    if (clientIdResource == 0) {
        throw AuthError(R.string.login_error_google_sin_cliente)
    }

    // Flujo del botón "Continuar con Google": muestra el selector de cuentas
    // y, si el celular no tiene ninguna, ofrece agregar una
    val googleIdOption = GetSignInWithGoogleOption.Builder(context.getString(clientIdResource))
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val credential = credentialManager.getCredential(context, request).credential
        if (
            credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } else {
            throw AuthError(R.string.login_error_google_credencial)
        }
    } catch (_: GetCredentialCancellationException) {
        null
    }
}
