package ar.edu.utn.coldsense.features.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ar.edu.utn.coldsense.features.device.detail.DetailScreen
import ar.edu.utn.coldsense.features.notificaciones.NotificacionesScreen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.IconButton
import ar.edu.utn.coldsense.model.Heladera
import ar.edu.utn.coldsense.model.HeladeraStatus
import ar.edu.utn.coldsense.model.calcularEstado
import ar.edu.utn.coldsense.model.cardBorder
import ar.edu.utn.coldsense.model.chipBackground
import ar.edu.utn.coldsense.model.color
import ar.edu.utn.coldsense.model.signalColor
import ar.edu.utn.coldsense.notifications.CambiosHeladeras
import ar.edu.utn.coldsense.ui.components.CommonHeader
import ar.edu.utn.coldsense.ui.components.ErrorMessage
import ar.edu.utn.coldsense.ui.components.RefrescoPeriodico
import ar.edu.utn.coldsense.ui.components.Spinner
import ar.edu.utn.coldsense.utils.formatTemperature
import ar.edu.utn.coldsense.ui.theme.ColdSenseTheme
import androidx.compose.ui.res.stringResource
import ar.edu.utn.coldsense.R

/*
 * ================================================================
 * HOME SCREEN
 * ================================================================
 */
class HomeScreen : Screen {

    val viewModel = HomeViewModel()

    @Composable
    override fun Content() {

        val navigator = LocalNavigator.current

        HomeContent(
            viewModel = viewModel,
            onHeladeraClick = { id -> navigator?.push(DetailScreen(id)) },
            onNotificaciones = { navigator?.push(NotificacionesScreen()) }
        )
    }
}

/*
 * ================================================================
 * HOME CONTENT
 * ================================================================
 */
@Composable
fun HomeContent(
    viewModel: HomeViewModel,
    onHeladeraClick: (Long) -> Unit,
    onNotificaciones: () -> Unit
) {

    // Estados
    val isLoading by viewModel.isLoading.collectAsState(false)
    val isError   by viewModel.isError.collectAsState(false)
    val heladeras by viewModel.heladeras.collectAsState()
    val hayNoLeidas by viewModel.hayNoLeidas.collectAsState()
    val reintentando by viewModel.reintentando.collectAsState()
    val cargadas by viewModel.cargadas.collectAsState()

    // Registro el celular para recibir las alertas
    LaunchedEffect(Unit) {
        viewModel.registrarParaAlertas()
    }

    // Carga de datos: al entrar y cada 3 segundos mientras se ve (también al volver a la app)
    RefrescoPeriodico {
        viewModel.loadHeladeras()
        viewModel.loadNotificaciones()
    }

    // Si llega una alerta con la app abierta, actualizo la lista
    LaunchedEffect(Unit) {
        CambiosHeladeras.cambios.collect {
            viewModel.loadHeladeras()
            viewModel.loadNotificaciones()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

        Column(modifier = Modifier.fillMaxSize()) {

            // Encabezado
            CommonHeader(
                title = stringResource(R.string.home_titulo),
                actions = {
                    // Campanita: con puntito si hay notificaciones sin leer
                    IconButton(onClick = onNotificaciones) {
                        BadgedBox(
                            badge = {
                                if (hayNoLeidas) {
                                    Badge(containerColor = ColdSenseTheme.colors.danger)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.notificaciones_titulo),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Spinner()
                }
            } else if (cargadas && heladeras.isEmpty()) {
                // El servidor respondió y el usuario no tiene ninguna
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Kitchen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.home_sin_heladeras),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Lista de heladeras
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = heladeras, key = { it.id }) { heladera ->
                        HeladeraCard(
                            heladera = heladera,
                            onClick = { onHeladeraClick(heladera.id) }
                        )
                    }
                }
            }
        }

        // Mensaje si hubo error
        if (isError) {
            ErrorMessage(
                errorText = stringResource(R.string.home_error_cargar),
                isLoading = reintentando,
                onClick = { viewModel.reintentar() }
            )
        }
    }
}

@Composable
private fun HeladeraCard(
    heladera: Heladera,
    onClick: () -> Unit
) {

    // Calculo el estado de la heladera con la temperatura actual y los límites
    val heladeraStatus = heladera.calcularEstado()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
            .border(
                BorderStroke(1.dp, heladeraStatus.cardBorder),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(ColdSenseTheme.colors.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Kitchen,
                contentDescription = null,
                tint = ColdSenseTheme.colors.primary,
                modifier = Modifier.fillMaxSize(0.6f)
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = heladera.nombre,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = ColdSenseTheme.colors.textPrimary,
                maxLines = 1
            )

            StatusChip(status = heladeraStatus)

            Text(
                text = formatTemperature(heladera.temperaturaActual),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = ColdSenseTheme.colors.textPrimary
            )
        }

        Icon(
            imageVector = heladeraStatus.signalIcon,
            contentDescription = stringResource(heladeraStatus.label),
            tint = heladeraStatus.signalColor,
            modifier = Modifier
                .align(Alignment.Top)
                .size(26.dp)
        )
    }
}

/**
 * Etiqueta pequeña con un punto de color y el texto del estado.
 *
 * @param status Estado que se quiere mostrar.
 */
@Composable
private fun StatusChip(
    status: HeladeraStatus
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(status.chipBackground)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Punto de color
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(status.color)
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Texto del estado
        Text(
            text = stringResource(status.label),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = status.color
        )
    }
}
