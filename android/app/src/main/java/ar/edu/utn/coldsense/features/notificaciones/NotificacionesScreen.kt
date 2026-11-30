package ar.edu.utn.coldsense.features.notificaciones

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.features.device.detail.DetailScreen
import ar.edu.utn.coldsense.model.Notificacion
import ar.edu.utn.coldsense.notifications.CambiosHeladeras
import ar.edu.utn.coldsense.ui.components.ErrorMessage
import ar.edu.utn.coldsense.ui.components.HeaderConVolver
import ar.edu.utn.coldsense.ui.components.Spinner
import ar.edu.utn.coldsense.ui.theme.ColdSenseTheme
import ar.edu.utn.coldsense.utils.formatUltimaLectura
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator

/*
 * ================================================================
 * NOTIFICACIONES (la campanita del Home)
 * Alertas de las heladeras e invitaciones para ver la heladera de otro.
 * ================================================================
 */
class NotificacionesScreen : Screen {

    private val viewModel = NotificacionesViewModel()

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current

        NotificacionesContent(
            viewModel = viewModel,
            onAbrirHeladera = { id -> navigator?.push(DetailScreen(id)) },
            onBack = { navigator?.pop() }
        )
    }
}

@Composable
private fun NotificacionesContent(
    viewModel: NotificacionesViewModel,
    onAbrirHeladera: (Long) -> Unit,
    onBack: () -> Unit
) {
    val notificaciones by viewModel.notificaciones.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isError by viewModel.isError.collectAsState()
    val respondiendo by viewModel.respondiendo.collectAsState()
    val errorResponder by viewModel.errorResponder.collectAsState()
    val noLeidas by viewModel.noLeidasAlAbrir.collectAsState()

    LaunchedEffect(Unit) { viewModel.cargar() }

    // Si llega una push con la pantalla abierta, aparece en la lista
    LaunchedEffect(Unit) {
        CambiosHeladeras.cambios.collect { viewModel.cargar() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            HeaderConVolver(titulo = stringResource(R.string.notificaciones_titulo), onBack = onBack)

            when {
                isLoading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) { Spinner() }

                notificaciones.isEmpty() && !isError -> SinNotificaciones()

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = notificaciones, key = { it.id }) { notificacion ->
                        NotificacionCard(
                            notificacion = notificacion,
                            sinLeer = notificacion.id in noLeidas || !notificacion.leida,
                            respondiendo = respondiendo != null && respondiendo == notificacion.invitacionId,
                            onAceptar = { viewModel.aceptar(notificacion) },
                            onRechazar = { viewModel.rechazar(notificacion) },
                            onClick = notificacion.heladeraId
                                ?.takeIf { !notificacion.esInvitacion || notificacion.estadoInvitacion == Notificacion.ESTADO_ACEPTADA }
                                ?.let { id -> { onAbrirHeladera(id) } }
                        )
                    }
                }
            }
        }

        if (isError) {
            ErrorMessage(
                errorText = stringResource(R.string.notificaciones_error),
                onClick = { viewModel.cargar() }
            )
        }

        if (errorResponder) {
            ErrorMessage(
                errorText = stringResource(R.string.notificaciones_error_responder),
                buttonText = stringResource(R.string.comun_aceptar),
                onClick = viewModel::cerrarErrorResponder
            )
        }
    }
}

/** Estado vacío: "No tenés ninguna notificación". */
@Composable
private fun SinNotificaciones() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsNone,
            contentDescription = null,
            tint = ColdSenseTheme.colors.textSecondary,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.notificaciones_vacio),
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            color = ColdSenseTheme.colors.textSecondary
        )
    }
}

/**
 * Una notificación. Si es una invitación pendiente muestra Aceptar / Rechazar.
 *
 * @param sinLeer muestra el puntito.
 * @param onClick null si no lleva a ningún lado (ej: invitación sin aceptar).
 */
@Composable
private fun NotificacionCard(
    notificacion: Notificacion,
    sinLeer: Boolean,
    respondiendo: Boolean,
    onAceptar: () -> Unit,
    onRechazar: () -> Unit,
    onClick: (() -> Unit)?
) {
    val colors = ColdSenseTheme.colors
    val (icono, color) = notificacion.icono()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(1.dp, colors.border), RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = notificacion.titulo,
                    fontSize = 15.sp,
                    fontWeight = if (sinLeer) FontWeight.Bold else FontWeight.SemiBold,
                    color = colors.textPrimary
                )
                Text(
                    text = notificacion.texto,
                    fontSize = 14.sp,
                    color = colors.textSecondary
                )
                Text(
                    text = formatUltimaLectura(notificacion.fecha),
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }

            // Puntito de "sin leer"
            if (sinLeer) {
                val descripcion = stringResource(R.string.notificaciones_sin_leer)
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp, top = 4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .semantics { contentDescription = descripcion }
                )
            }
        }

        if (notificacion.esInvitacion) {
            Spacer(modifier = Modifier.height(12.dp))
            when (notificacion.estadoInvitacion) {
                Notificacion.ESTADO_PENDIENTE -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onRechazar,
                        enabled = !respondiendo,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.notificaciones_rechazar))
                    }
                    Button(
                        onClick = onAceptar,
                        enabled = !respondiendo,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.notificaciones_aceptar))
                    }
                }

                Notificacion.ESTADO_ACEPTADA -> Text(
                    text = stringResource(R.string.notificaciones_aceptada),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.success
                )

                Notificacion.ESTADO_RECHAZADA -> Text(
                    text = stringResource(R.string.notificaciones_rechazada),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textSecondary
                )
            }
        }
    }
}

@Composable
private fun Notificacion.icono(): Pair<ImageVector, Color> {
    val colors = ColdSenseTheme.colors
    return when (tipo) {
        Notificacion.TIPO_INVITACION -> Icons.Default.PersonAdd to colors.primary
        Notificacion.TIPO_INVITACION_ACEPTADA -> Icons.Default.CheckCircle to colors.success
        else -> Icons.Default.Warning to colors.danger
    }
}
