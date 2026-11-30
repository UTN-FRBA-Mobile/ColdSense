package com.coldwatch.backend.config;

import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.UsuarioService;
import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Modo demo (sin credenciales de Firebase Admin): no se pueden verificar tokens. */
class ModoDemoFilterTest {

    @SuppressWarnings("unchecked")
    private final ObjectProvider<FirebaseAuth> sinFirebase = mock(ObjectProvider.class);

    private final FirebaseAuthenticationFilter filtro =
            new FirebaseAuthenticationFilter(sinFirebase, new UsuarioService(sinFirebase));

    @Test
    void sinTokenDesdeEstaPcEsElUsuarioDemo() throws Exception {
        MockHttpServletRequest pedido = new MockHttpServletRequest("GET", "/heladeras");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        filtro.doFilter(pedido, respuesta, new MockFilterChain());

        assertThat(respuesta.getStatus()).isEqualTo(200);
        assertThat(pedido.getAttribute(FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE)).isEqualTo(Usuario.DEMO);
    }

    @Test
    void conTokenDesdeEstaPcNoEsElUsuarioDemo() throws Exception {
        // Un usuario real (ej: entró con Google) no tiene que ver las heladeras de ejemplo del demo
        MockHttpServletRequest pedido = new MockHttpServletRequest("GET", "/heladeras");
        pedido.addHeader("Authorization", "Bearer token-de-google");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();

        filtro.doFilter(pedido, respuesta, new MockFilterChain());

        assertThat(respuesta.getStatus()).isEqualTo(401);
        assertThat(pedido.getAttribute(FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE)).isNull();
    }
}
