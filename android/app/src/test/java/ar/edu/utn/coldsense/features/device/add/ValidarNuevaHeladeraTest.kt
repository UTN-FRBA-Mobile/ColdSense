package ar.edu.utn.coldsense.features.device.add

import ar.edu.utn.coldsense.model.HeladeraRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ar.edu.utn.coldsense.R

class ValidarNuevaHeladeraTest {

    @Test
    fun formularioValido_armaElRequest() {
        val resultado = validarConWifiDePrueba("  Heladera Bar ", "2", "6", "15")

        assertEquals(
            ValidacionHeladera.Ok(
                HeladeraRequest(
                    nombre = "Heladera Bar",
                    temperaturaMinima = 2.0,
                    temperaturaMaxima = 6.0,
                    intervaloLecturaMinutos = 15,
                    ssidWifi = RED_WIFI,
                    claveWifi = CLAVE_WIFI
                )
            ),
            resultado
        )
    }

    @Test
    fun aceptaComaDecimalYNegativos() {
        val resultado = validarConWifiDePrueba("Freezer", "-20,5", "-18", "10")

        assertEquals(
            ValidacionHeladera.Ok(
                HeladeraRequest(
                    nombre = "Freezer",
                    temperaturaMinima = -20.5,
                    temperaturaMaxima = -18.0,
                    intervaloLecturaMinutos = 10,
                    ssidWifi = RED_WIFI,
                    claveWifi = CLAVE_WIFI
                )
            ),
            resultado
        )
    }

    @Test
    fun nombreVacio_esError() {
        assertTrue(validarConWifiDePrueba("   ", "2", "6", "10") is ValidacionHeladera.Error)
    }

    @Test
    fun temperaturaNoNumerica_esError() {
        assertTrue(validarConWifiDePrueba("Heladera", "abc", "6", "10") is ValidacionHeladera.Error)
        assertTrue(validarConWifiDePrueba("Heladera", "2", "", "10") is ValidacionHeladera.Error)
    }

    @Test
    fun minimaMayorQueMaxima_esError() {
        assertEquals(
            ValidacionHeladera.Error(R.string.validacion_minima_mayor_que_maxima),
            validarConWifiDePrueba("Heladera", "8", "2", "10")
        )
    }

    @Test
    fun intervaloInvalido_esError() {
        assertTrue(validarConWifiDePrueba("Heladera", "2", "6", "0") is ValidacionHeladera.Error)
        assertTrue(validarConWifiDePrueba("Heladera", "2", "6", "diez") is ValidacionHeladera.Error)
    }

    @Test
    fun ssidVacio_esError() {
        assertEquals(
            ValidacionHeladera.Error(R.string.validacion_ssid_wifi),
            validarNuevaHeladera("Heladera", "2", "6", "10", "", CLAVE_WIFI)
        )
    }

    @Test
    fun claveWifiVacia_esError() {
        assertEquals(
            ValidacionHeladera.Error(R.string.validacion_clave_wifi),
            validarNuevaHeladera("Heladera", "2", "6", "10", RED_WIFI, "")
        )
    }

    private fun validarConWifiDePrueba(
        nombre: String,
        minima: String,
        maxima: String,
        intervalo: String
    ) = validarNuevaHeladera(
        nombre, minima, maxima, intervalo, RED_WIFI, CLAVE_WIFI
    )

    private companion object {
        const val RED_WIFI = "Casa"
        const val CLAVE_WIFI = "clave-wifi"
    }
}
