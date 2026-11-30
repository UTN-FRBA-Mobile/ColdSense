package ar.edu.utn.coldsense.data.auth

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.fragment.app.FragmentActivity

/**
 * Login con la huella del celular (API de biometría de Android, BiometricPrompt).
 *
 * No guarda la contraseña: la sesión de Firebase ya queda abierta en el celular.
 * Si el usuario activa la huella en Configuración, al abrir la app se le pide
 * la huella antes de entrar, en vez de pasar directo al Home.
 */
object Huella {

    private const val PREFS = "huella"
    private const val CLAVE_ACTIVADA = "activada"

    /** Si el celular tiene sensor y al menos una huella registrada. */
    fun disponible(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    /** Si el usuario eligió entrar con huella. */
    fun activada(context: Context): Boolean =
        prefs(context).getBoolean(CLAVE_ACTIVADA, false)

    fun cambiar(context: Context, activada: Boolean) {
        prefs(context).edit { putBoolean(CLAVE_ACTIVADA, activada) }
    }

    /** Se pide la huella solo si está activada y el celular todavía la soporta. */
    fun requerida(context: Context): Boolean = activada(context) && disponible(context)

    /**
     * Muestra el cartel del sistema para poner la huella.
     *
     * @param onExito La huella coincidió.
     * @param onError Falló o se canceló; recibe el mensaje del sistema, o null si
     * el usuario lo cerró él mismo (no hace falta mostrar nada).
     */
    fun autenticar(
        activity: FragmentActivity,
        titulo: String,
        subtitulo: String,
        cancelar: String,
        onExito: () -> Unit,
        onError: (CharSequence?) -> Unit
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onExito()
            }

            // Un dedo que no coincide no es un error final: el cartel deja reintentar solo
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val cancelado = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                onError(if (cancelado) null else errString)
            }
        }

        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titulo)
            .setSubtitle(subtitulo)
            .setNegativeButtonText(cancelar)
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()
        prompt.authenticate(info)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
