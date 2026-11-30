package com.coldwatch.backend.service;

import com.coldwatch.backend.model.Usuario;
import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sabe qué usuarios existen, para poder invitarlos a una heladera por su email.
 *
 * Con Firebase se le pregunta a Firebase Authentication (así se encuentra a cualquier usuario
 * registrado, aunque nunca haya abierto la app). Además se recuerda a cada usuario que hace
 * una llamada; en modo demo (sin Firebase) esos y los usuarios mock son los únicos que existen.
 */
@Service
public class UsuarioService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioService.class);

    // email en minúsculas -> usuario
    private final Map<String, Usuario> porEmail = new ConcurrentHashMap<>();

    // null en modo demo (sin credenciales de Firebase Admin)
    private final FirebaseAuth firebaseAuth;

    public UsuarioService(ObjectProvider<FirebaseAuth> firebaseAuth) {
        this.firebaseAuth = firebaseAuth.getIfAvailable();
        Usuario.DEMOS.forEach(this::registrar);
    }

    /** Lo llama el filtro de autenticación con cada usuario que hace una llamada. */
    public void registrar(Usuario usuario) {
        if (usuario.email() != null) {
            porEmail.put(normalizar(usuario.email()), usuario);
        }
    }

    public Optional<Usuario> buscarPorEmail(String email) {
        String clave = normalizar(email);

        Usuario conocido = porEmail.get(clave);
        if (conocido != null) {
            return Optional.of(conocido);
        }
        if (firebaseAuth == null) {
            return Optional.empty();
        }

        try {
            UserRecord registro = firebaseAuth.getUserByEmail(clave);
            if (registro == null) {
                return Optional.empty();
            }
            Usuario usuario = new Usuario(registro.getUid(), registro.getEmail());
            registrar(usuario);
            return Optional.of(usuario);
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() != AuthErrorCode.USER_NOT_FOUND) {
                log.warn("No se pudo buscar el usuario {} en Firebase: {}", clave, e.getMessage());
            }
            return Optional.empty();
        }
    }

    private static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
