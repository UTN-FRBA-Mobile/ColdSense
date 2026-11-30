package ar.edu.utn.coldsense.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ar.edu.utn.coldsense.ui.theme.ColdSenseTheme
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import ar.edu.utn.coldsense.R

/**
 * Destinos fijos de la barra de navegación inferior (a los costados).
 *
 * @param label Texto que se muestra debajo del ícono (recurso de strings.xml).
 * @param icon Ícono que representa al destino.
 */
enum class BottomNavDestination(
    @StringRes val label: Int,
    val icon: ImageVector
) {
    Home(R.string.nav_inicio, Icons.Default.Home),
    Settings(R.string.nav_configuracion, Icons.Default.Settings)
}

/**
 * Botón del medio de la barra: cambia según la pantalla (ej: agregar en el Home,
 * editar en el detalle de una heladera). Puede quedar seleccionado durante el
 * flujo de agregar, aunque no tenga una acción mientras ese flujo está abierto.
 */
data class AccionCentral(
    @StringRes val label: Int,
    val icon: ImageVector,
    val onClick: (() -> Unit)?,
    val selected: Boolean = false
)

/**
 * Componente reutilizable que muestra una barra de navegación
 * flotante en la parte inferior de la pantalla, con un estilo
 * "glass" (vidrio translúcido) similar al de iOS.
 *
 * Los colores se adaptan al tema (claro u oscuro) por defecto.
 *
 * @param selectedDestination Destino actualmente seleccionado (null si la pantalla no es ninguno).
 * @param onDestinationSelected Acción que se ejecutará al presionar un destino.
 * @param accionCentral Botón del medio; si es null su lugar queda vacío, así
 * Inicio y Configuración no se mueven entre pantallas.
 * @param modifier Modificador opcional para personalizar el contenedor.
 * @param contentColor Color base de los íconos y textos.
 * @param glassColor Color base del vidrio translúcido.
 */
@Composable
fun NavigationBar(
    selectedDestination: BottomNavDestination?,
    onDestinationSelected: (BottomNavDestination) -> Unit,
    accionCentral: AccionCentral?,
    modifier: Modifier = Modifier,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    glassColor: Color = MaterialTheme.colorScheme.surface
) {
    // Forma de píldora (bordes 100% redondeados) para la barra completa
    val barShape = RoundedCornerShape(percent = 50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(barShape)
                // Fondo translúcido con degradado para simular el vidrio
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            glassColor.copy(alpha = 0.80f),
                            glassColor.copy(alpha = 0.60f)
                        )
                    )
                )
                // Borde: reflejo blanco arriba y borde sutil abajo para que se
                // distinga también sobre fondos claros
                .border(
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                ColdSenseTheme.colors.glassReflection,
                                contentColor.copy(alpha = 0.15f)
                            )
                        )
                    ),
                    shape = barShape
                )
                // Mismo padding en los 4 lados para que las curvas de los
                // ítems queden concéntricas con las de la barra
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            val home = BottomNavDestination.Home
            NavigationItem(
                modifier = Modifier.weight(1f),
                label = home.label,
                icon = home.icon,
                selected = selectedDestination == home,
                contentColor = contentColor,
                onClick = { onDestinationSelected(home) }
            )

            // En el flujo de agregar puede permanecer resaltado aunque no sea accionable.
            if (accionCentral != null) {
                NavigationItem(
                    modifier = Modifier.weight(1f),
                    label = accionCentral.label,
                    icon = accionCentral.icon,
                    selected = accionCentral.selected,
                    contentColor = contentColor,
                    onClick = accionCentral.onClick
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            val settings = BottomNavDestination.Settings
            NavigationItem(
                modifier = Modifier.weight(1f),
                label = settings.label,
                icon = settings.icon,
                selected = selectedDestination == settings,
                contentColor = contentColor,
                onClick = { onDestinationSelected(settings) }
            )
        }
    }
}

/**
 * Ítem individual de la barra de navegación. Muestra el ícono
 * y el texto, resaltando el que está seleccionado.
 *
 * @param modifier Modificador del contenedor (recibe el weight desde el Row).
 * @param label Texto del ítem (recurso de strings.xml).
 * @param icon Ícono del ítem.
 * @param selected Indica si el ítem está seleccionado.
 * @param contentColor Color base de los íconos y textos.
 * @param onClick Acción que se ejecutará al presionar el ítem.
 */
@Composable
private fun NavigationItem(
    modifier: Modifier = Modifier,
    @StringRes label: Int,
    icon: ImageVector,
    selected: Boolean,
    contentColor: Color,
    onClick: (() -> Unit)?
) {
    // Animación suave de color entre estado seleccionado y no seleccionado
    val tint by animateColorAsState(
        targetValue = if (selected) contentColor else contentColor.copy(alpha = 0.55f),
        label = "navItemTint"
    )

    // Se anima hacia el mismo color con alpha 0 (y no hacia Color.Transparent)
    // para evitar que la transición pase por tonos grises
    val highlight by animateColorAsState(
        targetValue = contentColor.copy(alpha = if (selected) 0.12f else 0f),
        label = "navItemHighlight"
    )

    // Contenedor de ancho fijo (1/3 de la barra): el resaltado ocupa
    // todo el ancho para que los tres ítems se vean iguales
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(highlight)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = onClick != null,
                onClick = { onClick?.invoke() }
            )
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {

        // Contenido centrado dentro del ítem
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            // Ícono del destino
            Icon(
                imageVector = icon,
                contentDescription = stringResource(label),
                tint = tint,
                modifier = Modifier.size(26.dp)
            )

            // Texto del destino
            Text(
                text = stringResource(label),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
