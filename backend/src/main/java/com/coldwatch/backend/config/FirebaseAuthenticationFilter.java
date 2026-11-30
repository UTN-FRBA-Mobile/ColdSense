package com.coldwatch.backend.config;

import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.UsuarioService;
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

    // Qué usuario mock es el que llama sin token (ver Usuario.DEMO_2)
    private static final String HEADER_USUARIO_DEMO = "X-Usuario-Demo";

    private static final Logger log = LoggerFactory.getLogger(FirebaseAuthenticationFilter.class);

    // null en modo demo (no hay credenciales de Firebase Admin para verificar tokens)
    private final FirebaseAuth firebaseAuth;

    // Recuerda a cada usuario que llama, para poder invitarlo por email
    private final UsuarioService usuarioService;

    public FirebaseAuthenticationFilter(ObjectProvider<FirebaseAuth> firebaseAuth, UsuarioService usuarioService) {
        this.firebaseAuth = firebaseAuth.getIfAvailable();
        this.usuarioService = usuarioService;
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
        if (esDeLaMismaPc(request) && authorization == null) {
            request.setAttribute(USUARIO_ATTRIBUTE, Usuario.demo(request.getHeader(HEADER_USUARIO_DEMO)));
            filterChain.doFilter(request, response);
            return;
        }

        // Modo demo: sin credenciales no se puede verificar ningún token. Una llamada con token es de un
        // usuario real (ej: entró con Google); no se la trata como el demo, porque vería sus heladeras de ejemplo
        if (firebaseAuth == null) {
            if (authorization != null) {
                log.warn("MODO DEMO: se rechazó una llamada con token de Firebase. "
                        + "Configurá GOOGLE_APPLICATION_CREDENTIALS para usar cuentas reales.");
            }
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
            Usuario usuario = new Usuario(decodedToken.getUid(), decodedToken.getEmail());
            usuarioService.registrar(usuario);
            request.setAttribute(USUARIO_ATTRIBUTE, usuario);
            filterChain.doFilter(request, response);
        } catch (FirebaseAuthException exception) {
            // Sin el token: solo el motivo (vencido, de otro proyecto, firma inválida...)
            log.warn("Token de Firebase rechazado ({}): {}", exception.getAuthErrorCode(), exception.getMessage());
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
