package ar.edu.utn.coldsense.features.device.add

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ar.edu.utn.coldsense.features.device.DispositivoEncontradoCard
import ar.edu.utn.coldsense.model.DispositivoEncontrado
import ar.edu.utn.coldsense.ui.components.ErrorMessage
import ar.edu.utn.coldsense.ui.components.FormField
import ar.edu.utn.coldsense.ui.components.NextButton
import ar.edu.utn.coldsense.ui.theme.ColdSenseTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.shape.RoundedCornerShape
import ar.edu.utn.coldsense.R

/*
 * ================================================================
 * ADD DEVICE SCREEN
 * ================================================================
 */
class AddDeviceScreen(
    private val dispositivo: DispositivoEncontrado
) : Screen {

    private val viewModel = AddDeviceViewModel()

    @Composable
    override fun Content() {

        val navigator = LocalNavigator.current

        AddDeviceContent(
            dispositivo = dispositivo,
            viewModel = viewModel,
            onBack = { navigator?.pop() },
            // Vuelvo al Home salteando la búsqueda. El Home recarga la lista y aparece la heladera nueva
            onCreated = { navigator?.popUntilRoot() }
        )
    }
}

/*
 * ================================================================
 * ADD DEVICE CONTENT
 * ================================================================
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddDeviceContent(
    dispositivo: DispositivoEncontrado,
    viewModel: AddDeviceViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {

    // Estados
    val nombre by viewModel.nombre.collectAsState()
    val ssidWifi by viewModel.ssidWifi.collectAsState()
    val claveWifi by viewModel.claveWifi.collectAsState()
    val redesWifi by viewModel.redesWifi.collectAsState()
    val isScanningWifi by viewModel.isScanningWifi.collectAsState()
    val wifiScanMessage by viewModel.wifiScanMessage.collectAsState()
    val temperaturaMinima by viewModel.temperaturaMinima.collectAsState()
    val temperaturaMaxima by viewModel.temperaturaMaxima.collectAsState()
    val intervalo by viewModel.intervalo.collectAsState()
    val validationError by viewModel.validationError.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val isCreated by viewModel.isCreated.collectAsState()
    val context = LocalContext.current

    val permisoUbicacionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            viewModel.buscarRedesWifi(context)
        } else {
            viewModel.onWifiPermissionDenied()
        }
    }

    fun buscarRedesWifi() {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.buscarRedesWifi(context)
        } else {
            permisoUbicacionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Al abrir el formulario se listan automáticamente las redes cercanas.
    LaunchedEffect(Unit) {
        buscarRedesWifi()
    }

    // Cuando se crea, vuelvo al Home
    LaunchedEffect(isCreated) {
        if (isCreated) onCreated()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {

            AddDeviceHeader(onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                // Sensor que se va a vincular
                DispositivoEncontradoCard(dispositivo = dispositivo)

                Text(
                    text = stringResource(R.string.agregar_descripcion),
                    fontSize = 14.sp,
                    color = ColdSenseTheme.colors.textSecondary
                )

                WifiNetworkSelector(
                    ssid = ssidWifi,
                    networks = redesWifi,
                    isScanning = isScanningWifi,
                    scanMessage = wifiScanMessage,
                    onSsidChange = viewModel::onSsidWifiChange,
                    onScan = ::buscarRedesWifi
                )

                FormField(
                    label = stringResource(R.string.campo_clave_wifi),
                    value = claveWifi,
                    onValueChange = viewModel::onClaveWifiChange,
                    placeholder = stringResource(R.string.campo_clave_wifi_ejemplo),
                    keyboardType = KeyboardType.Password,
                    visualTransformation = PasswordVisualTransformation()
                )

                FormField(
                    label = stringResource(R.string.campo_nombre),
                    value = nombre,
                    onValueChange = viewModel::onNombreChange,
                    placeholder = stringResource(R.string.campo_nombre_ejemplo),
                    keyboardType = KeyboardType.Text
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FormField(
                        label = stringResource(R.string.campo_temp_minima),
                        value = temperaturaMinima,
                        onValueChange = viewModel::onTemperaturaMinimaChange,
                        placeholder = stringResource(R.string.campo_temp_minima_ejemplo),
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                    FormField(
                        label = stringResource(R.string.campo_temp_maxima),
                        value = temperaturaMaxima,
                        onValueChange = viewModel::onTemperaturaMaximaChange,
                        placeholder = stringResource(R.string.campo_temp_maxima_ejemplo),
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f)
                    )
                }

                FormField(
                    label = stringResource(R.string.campo_intervalo),
                    value = intervalo,
                    onValueChange = viewModel::onIntervaloChange,
                    placeholder = AddDeviceViewModel.INTERVALO_DEFAULT.toString(),
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                )

                // Error de validación del formulario
                validationError?.let { mensaje ->
                    Text(
                        text = stringResource(mensaje),
                        fontSize = 13.sp,
                        color = ColdSenseTheme.colors.danger
                    )
                }
            }

            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                NextButton(
                    onClick = { viewModel.guardar(dispositivo.numeroSerie) },
                    enabled = !isSaving,
                    text = stringResource(R.string.agregar_guardar),
                    isLoading = isSaving
                )
            }
        }

        // Overlay de error del servidor
        errorMessage?.let { mensaje ->
            ErrorMessage(
                errorText = stringResource(mensaje),
                buttonText = stringResource(R.string.comun_aceptar),
                onClick = viewModel::dismissError
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WifiNetworkSelector(
    ssid: String,
    networks: List<String>,
    isScanning: Boolean,
    scanMessage: Int?,
    onSsidChange: (String) -> Unit,
    onScan: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val mostrarMenu = expanded && networks.isNotEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(R.string.wifi_ayuda),
            fontSize = 12.sp,
            color = ColdSenseTheme.colors.textSecondary
        )

        ExposedDropdownMenuBox(
            expanded = mostrarMenu,
            onExpandedChange = { if (networks.isNotEmpty()) expanded = it }
        ) {
            OutlinedTextField(
                value = ssid,
                onValueChange = onSsidChange,
                label = { Text(stringResource(R.string.campo_ssid_wifi)) },
                placeholder = { Text(stringResource(R.string.campo_ssid_wifi_ejemplo)) },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = mostrarMenu)
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = mostrarMenu,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 240.dp)
            ) {
                networks.forEach { network ->
                    DropdownMenuItem(
                        text = { Text(network) },
                        onClick = {
                            onSsidChange(network)
                            expanded = false
                        }
                    )
                }
            }
        }

        TextButton(
            onClick = onScan,
            enabled = !isScanning,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 8.dp,
                vertical = 4.dp
            )
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                stringResource(
                    if (isScanning) R.string.wifi_buscar_redes_cargando
                    else R.string.wifi_buscar_redes
                )
            )
        }

        scanMessage?.let { mensaje ->
            Text(
                text = stringResource(mensaje),
                fontSize = 12.sp,
                color = ColdSenseTheme.colors.textSecondary
            )
        }
    }
}

/*
 * ================================================================
 * HEADER
 * ================================================================
 */
@Composable
private fun AddDeviceHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.comun_volver),
                tint = ColdSenseTheme.colors.textPrimary
            )
        }

        Text(
            text = stringResource(R.string.agregar_titulo),
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = ColdSenseTheme.colors.textPrimary
        )

        // Espacio del mismo ancho que el botón de volver, para centrar el título
        Spacer(modifier = Modifier.size(48.dp))
    }
}
