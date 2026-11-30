package ar.edu.utn.coldsense.features.navegacion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ar.edu.utn.coldsense.R
import ar.edu.utn.coldsense.features.device.add.AddDeviceScreen
import ar.edu.utn.coldsense.features.device.detail.DetailScreen
import ar.edu.utn.coldsense.features.device.edit.EditDeviceScreen
import ar.edu.utn.coldsense.features.device.search.SearchDeviceScreen
import ar.edu.utn.coldsense.features.home.HomeScreen
import ar.edu.utn.coldsense.features.settings.SettingsScreen
import ar.edu.utn.coldsense.ui.components.AccionCentral
import ar.edu.utn.coldsense.ui.components.BottomNavDestination
import ar.edu.utn.coldsense.ui.components.NavigationBar
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator

/**
 * Muestra la pantalla actual con la barra de navegación abajo.
 *
 * La barra aparece en Inicio, detalle, configuración y durante el flujo de
 * agregar una heladera. El botón central permite iniciar ese flujo también
 * desde Configuración. Se oculta mientras el teclado está abierto para no
 * tapar los formularios.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppConBarra(navigator: Navigator) {
    val pantalla = navigator.lastItem

    val accionCentral = when (pantalla) {
        is HomeScreen -> AccionCentral(
            R.string.nav_agregar,
            Icons.Default.Add,
            onClick = { navigator.push(SearchDeviceScreen()) }
        )
        is SettingsScreen -> AccionCentral(
            R.string.nav_agregar,
            Icons.Default.Add,
            onClick = { navigator.push(SearchDeviceScreen()) }
        )
        is SearchDeviceScreen, is AddDeviceScreen ->
            AccionCentral(
                label = R.string.nav_agregar,
                icon = Icons.Default.Add,
                onClick = null,
                selected = true
            )
        is DetailScreen -> AccionCentral(
            R.string.nav_editar,
            Icons.Default.Edit,
            onClick = { navigator.push(EditDeviceScreen(pantalla.heladeraId)) }
        )
        else -> null
    }

    val mostrarBarra =
        (accionCentral != null || pantalla is SettingsScreen) && !WindowInsets.isImeVisible

    Column(modifier = Modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                // La barra ya deja el espacio de los botones del sistema:
                // así las pantallas no lo vuelven a sumar
                .then(
                    if (mostrarBarra) Modifier.consumeWindowInsets(WindowInsets.navigationBars)
                    else Modifier
                )
        ) {
            CurrentScreen()
        }

        if (mostrarBarra) {
            NavigationBar(
                selectedDestination = when (pantalla) {
                    is HomeScreen -> BottomNavDestination.Home
                    is SettingsScreen -> BottomNavDestination.Settings
                    else -> null
                },
                onDestinationSelected = { destino ->
                    when (destino) {
                        BottomNavDestination.Home -> irAlHome(navigator)
                        BottomNavDestination.Settings -> {
                            if (pantalla !is SettingsScreen) {
                                irAlHome(navigator)
                                navigator.push(SettingsScreen())
                            }
                        }
                    }
                },
                accionCentral = accionCentral
            )
        }
    }
}

/** Vuelve al Home sin apilar pantallas: el Home es la primera después del login. */
private fun irAlHome(navigator: Navigator) {
    if (navigator.items.first() is HomeScreen) {
        navigator.popUntilRoot()
    } else {
        navigator.replaceAll(HomeScreen())
    }
}
