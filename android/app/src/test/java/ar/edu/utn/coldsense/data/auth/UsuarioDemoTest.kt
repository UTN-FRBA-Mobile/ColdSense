package ar.edu.utn.coldsense.data.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UsuarioDemoTest {

    @Test
    fun cadaUsuarioMockTieneSuUid() {
        assertEquals("demo", usuarioDemo(AuthCredentials("demo@coldsense.com", "demo1234")))
        assertEquals("demo2", usuarioDemo(AuthCredentials("demo2@coldsense.com", "demo1234")))
        assertNull(usuarioDemo(AuthCredentials("demo2@coldsense.com", "otra")))
    }

    @Test
    fun emailYContrasenaDelDemo_esUsuarioDemo() {
        assertTrue(esUsuarioDemo(AuthCredentials("demo@coldsense.com", "demo1234")))
    }

    @Test
    fun emailSinDistinguirMayusculas_esUsuarioDemo() {
        assertTrue(esUsuarioDemo(AuthCredentials("Demo@ColdSense.com", "demo1234")))
    }

    @Test
    fun contrasenaIncorrecta_noEsUsuarioDemo() {
        assertFalse(esUsuarioDemo(AuthCredentials("demo@coldsense.com", "otra")))
        assertFalse(esUsuarioDemo(AuthCredentials("demo@coldsense.com", "DEMO1234")))
    }

    @Test
    fun otroEmail_noEsUsuarioDemo() {
        assertFalse(esUsuarioDemo(AuthCredentials("alguien@coldsense.com", "demo1234")))
    }
}
