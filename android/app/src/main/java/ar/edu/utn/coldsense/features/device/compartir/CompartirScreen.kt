package ar.edu.utn.coldsense.features.device.compartir

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.ui.components.HeaderConVolver
import ar.edu.utn.coldsense.ui.components.NextButton
import ar.edu.utn.coldsense.ui.theme.ColdSenseTheme
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator

/*
 * ================================================================
 * COMPARTIR HELADERA
 * Se invita a otro usuario por su email. Si existe, le llega una
 * notificación para aceptar la invitación.
 * ================================================================
 */
class CompartirScreen(
    private val heladeraId: Long,
    private val nombreHeladera: String
) : Screen {

    private val viewModel = CompartirViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val state by viewModel.uiState.collectAsState()

        CompartirContent(
            nombreHeladera = nombreHeladera,
            state = state,
            onEnviar = { email -> viewModel.invitar(heladeraId, email) },
            onEmailChange = viewModel::limpiarMensajes,
            onBack = { navigator?.pop() }
        )
    }
}

@Composable
private fun CompartirContent(
    nombreHeladera: String,
    state: CompartirUiState,
    onEnviar: (String) -> Unit,
    onEmailChange: () -> Unit,
    onBack: () -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HeaderConVolver(titulo = stringResource(R.string.compartir_titulo), onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = null,
                tint = ColdSenseTheme.colors.primary,
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.CenterHorizontally)
            )

            Text(
                text = stringResource(R.string.compartir_descripcion, nombreHeladera),
                fontSize = 15.sp,
                color = ColdSenseTheme.colors.textSecondary
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onEmailChange()
                },
                label = { Text(stringResource(R.string.compartir_email)) },
                singleLine = true,
                isError = state.error != null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = { onEnviar(email) }),
                modifier = Modifier.fillMaxWidth()
            )

            state.error?.let { error ->
                Mensaje(
                    icono = Icons.Default.ErrorOutline,
                    texto = stringResource(error),
                    color = ColdSenseTheme.colors.danger,
                    fondo = ColdSenseTheme.colors.dangerBackground
                )
            }

            state.enviadaA?.let { destinatario ->
                Mensaje(
                    icono = Icons.Default.CheckCircle,
                    texto = stringResource(R.string.compartir_enviada, destinatario),
                    color = ColdSenseTheme.colors.success,
                    fondo = ColdSenseTheme.colors.successBackground
                )
            }

            NextButton(
                onClick = { onEnviar(email) },
                enabled = email.isNotBlank() && !state.enviando,
                text = stringResource(R.string.compartir_enviar),
                isLoading = state.enviando
            )
        }
    }
}

/** Recuadro con el resultado de la invitación (error o enviada). */
@Composable
private fun Mensaje(
    icono: ImageVector,
    texto: String,
    color: Color,
    fondo: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(fondo)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = texto, color = color, fontSize = 14.sp)
    }
}
