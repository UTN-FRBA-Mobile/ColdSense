package com.coldwatch.backend.config;

import com.coldwatch.backend.model.Usuario;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/**
 * Rejects requests without a valid Firebase Authentication ID token,
 * except token-less requests from this same PC (the demo user and the sensor simulator).
 * In demo mode (no Firebase Admin credentials) only requests from this same PC are accepted.
 * The caller is left in the request as a {@link Usuario} under {@link #USUARIO_ATTRIBUTE}.
 */
@Component
public class FirebaseAuthenticationFilter extends OncePerRequestFilter {

    public static final String USUARIO_ATTRIBUTE = "usuario";

    private static final String BEARER_PREFIX = "Bearer ";

    private static final Logger log = LoggerFactory.getLogger(FirebaseAuthenticationFilter.class);

    // null en modo demo (no hay credenciales de Firebase Admin para verificar tokens)
    private final FirebaseAuth firebaseAuth;

    public FirebaseAuthenticationFilter(ObjectProvider<FirebaseAuth> firebaseAuth) {
        this.firebaseAuth = firebaseAuth.getIfAvailable();
        if (this.firebaseAuth == null) {
            log.warn("MODO DEMO: no hay credenciales de Firebase Admin (GOOGLE_APPLICATION_CREDENTIALS). "
                    + "Solo se aceptan llamadas desde esta PC (el emulador cuenta como esta PC) y no se mandan push.");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                   HttpServletResponse response,
                                   FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");

        // Sin token desde esta PC: es el usuario mock de los builds debug (la app corre en el emulador)
        // o el simulador de sensores (index.html), que no tiene login y usa sus propios endpoints.
        // Si mandan token se verifica igual; desde otra máquina o detrás de un proxy sigue siendo obligatorio.
        // Modo demo: sin credenciales no se puede verificar ningún token, así que todo lo que viene
        // de esta PC es el usuario demo (con el usuario mock de la app o con uno real, da igual)
        if (esDeLaMismaPc(request) && (authorization == null || firebaseAuth == null)) {
            request.setAttribute(USUARIO_ATTRIBUTE, Usuario.DEMO);
            filterChain.doFilter(request, response);
            return;
        }

        if (firebaseAuth == null) {
            writeUnauthorized(response);
            return;
        }

        if (authorization == null || !authorization.regionMatches(
                true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            writeUnauthorized(response);
            return;
        }

        String idToken = authorization.substring(BEARER_PREFIX.length()).trim();
        if (idToken.isEmpty()) {
            writeUnauthorized(response);
            return;
        }

        try {
            FirebaseToken decodedToken = firebaseAuth.verifyIdToken(idToken);
            request.setAttribute(USUARIO_ATTRIBUTE, new Usuario(decodedToken.getUid(), decodedToken.getEmail()));
            filterChain.doFilter(request, response);
        } catch (FirebaseAuthException exception) {
            writeUnauthorized(response);
        }
    }

    static boolean esDeLaMismaPc(HttpServletRequest request) {
        if (request.getHeader("X-Forwarded-For") != null || request.getHeader("Forwarded") != null) {
            return false;
        }
        try {
            return InetAddress.getByName(request.getRemoteAddr()).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private void writeUnauthorized(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(
                "{\"error\":\"unauthorized\",\"message\":\"Se requiere un token de Firebase válido.\"}"
        );
    }
}
