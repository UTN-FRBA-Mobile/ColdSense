package ar.edu.utn.coldsense.data.auth

import android.content.Context
import androidx.core.content.edit
import ar.edu.utn.coldsense.BuildConfig

/** Usuarios mock para probar la app sin cuenta de Firebase. Solo existen en los builds debug. */
const val DEMO_EMAIL = "demo@coldsense.com"
const val DEMO_PASSWORD = "demo1234"

/** Segundo usuario mock, para probar las invitaciones con un solo celular. Misma contraseña. */
const val DEMO_2_EMAIL = "demo2@coldsense.com"

// email -> uid en el backend (Usuario.DEMO y Usuario.DEMO_2)
private val USUARIOS_DEMO = mapOf(
    DEMO_EMAIL to "demo",
    DEMO_2_EMAIL to "demo2"
)

/** El uid del usuario mock con esas credenciales, o null si no es ninguno. */
fun usuarioDemo(credentials: AuthCredentials): String? =
    USUARIOS_DEMO[credentials.email.lowercase()]
        ?.takeIf { credentials.password == DEMO_PASSWORD }

fun esUsuarioDemo(credentials: AuthCredentials): Boolean = usuarioDemo(credentials) != null

/**
 * Qué usuario mock tiene la sesión abierta (null si ninguno). ApiClient lo manda en el header
 * X-Usuario-Demo, así el backend sabe si es el demo o el demo2.
 */
object SesionDemo {
    @Volatile
    var uid: String? = null
}

/**
 * Servicio de login de la app. En debug se puede entrar con los usuarios mock;
 * en release es directamente el de Firebase.
 */
fun crearAuthService(context: Context): AuthService {
    val firebase = FirebaseAuthService(context)
    return if (BuildConfig.DEBUG) DemoAuthService(context, firebase) else firebase
}

/**
 * Deja entrar con los usuarios mock sin pasar por Firebase; cualquier otro usuario
 * va a Firebase como siempre. Sin usuario de Firebase la app llama al backend sin
 * token, y el backend lo acepta solo desde la misma PC (el emulador o el celular por adb reverse).
 */
class DemoAuthService(
    context: Context,
    private val firebase: AuthService
) : AuthService {

    private val prefs = context.applicationContext
        .getSharedPreferences("usuario_demo", Context.MODE_PRIVATE)

    // uid del usuario mock con la sesión abierta. Las versiones anteriores guardaban solo
    // "activo" (siempre era el demo)
    private var uidActivo: String?
        get() = prefs.getString(CLAVE_UID, null)
            ?: if (prefs.getBoolean(CLAVE_ACTIVO, false)) "demo" else null
        set(value) {
            prefs.edit {
                putString(CLAVE_UID, value)
                remove(CLAVE_ACTIVO)
            }
            SesionDemo.uid = value
        }

    init {
        SesionDemo.uid = uidActivo
    }

    override val isSignedIn: Boolean
        get() = uidActivo != null || firebase.isSignedIn

    override suspend fun login(credentials: AuthCredentials): AuthResult {
        val uid = usuarioDemo(credentials)
        if (uid != null) {
            uidActivo = uid
            return AuthResult.Success
        }
        return firebase.login(credentials)
    }

    override suspend fun register(credentials: AuthCredentials): AuthResult =
        firebase.register(credentials)

    override suspend fun signInWithGoogle(idToken: String): AuthResult =
        firebase.signInWithGoogle(idToken)

    override suspend fun signOut() {
        uidActivo = null
        firebase.signOut()
    }

    private companion object {
        const val CLAVE_UID = "uid"
        const val CLAVE_ACTIVO = "activo"
    }
}
