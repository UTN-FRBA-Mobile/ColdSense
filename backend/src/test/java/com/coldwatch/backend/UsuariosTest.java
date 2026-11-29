package com.coldwatch.backend;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Prueba por HTTP que cada usuario vea solo lo suyo. FirebaseAuth es un mock que acepta
 * "token-ana" y "token-beto", así no hace falta un proyecto de Firebase real.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UsuariosTest {

    // Las heladeras de ejemplo de DatosIniciales, que son del usuario demo
    private static final int HELADERAS_DEMO = 5;

    @Autowired
    private TestRestTemplate rest;

    @LocalServerPort
    private int puerto;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @BeforeEach
    void setUp() throws Exception {
        aceptarToken("token-ana", "uid-ana", "ana@coldsense.com");
        aceptarToken("token-beto", "uid-beto", "beto@coldsense.com");
    }

    @Test
    void sinTokenDesdeEstaPcEsElUsuarioDemo() {
        ResponseEntity<String> respuesta = rest.getForEntity("/heladeras", String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(ids(rest.getForEntity("/heladeras", List.class).getBody())).hasSize(HELADERAS_DEMO);
        // El dueño no viaja en el JSON: la app recibe lo mismo que antes
        assertThat(respuesta.getBody()).doesNotContain("usuario");
    }

    @Test
    void cadaUsuarioVeSoloSusHeladeras() {
        Number id = crearHeladera("token-ana", "Heladera Ana");
        List<Object> deDemo = ids(rest.getForEntity("/heladeras", List.class).getBody());

        assertThat(ids(listar("token-ana"))).contains(id).doesNotContainAnyElementsOf(deDemo);
        assertThat(ids(listar("token-beto"))).doesNotContain(id).doesNotContainAnyElementsOf(deDemo);
        assertThat(deDemo).doesNotContain(id);

        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-ana").getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-beto").getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(llamar(HttpMethod.DELETE, "/heladeras/" + id, "token-beto").getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-ana").getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void elSimuladorVeLasHeladerasDeTodosDesdeEstaPc() {
        crearHeladera("token-ana", "Heladera para el simulador");

        ResponseEntity<String> respuesta = rest.getForEntity("/simulador/heladeras", String.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(respuesta.getBody())
                .contains("Heladera para el simulador", "ana@coldsense.com", "demo@coldsense.com");
    }

    @Test
    void elSimuladorNoSePuedeUsarDesdeOtraMaquinaNiConToken() {
        // Desde otra máquina el token de Ana sirve para lo suyo...
        assertThat(desdeOtraMaquina("/heladeras").getStatusCode()).isEqualTo(HttpStatus.OK);

        // ...pero no para el simulador, aunque la ruta venga escrita de otra forma
        for (String ruta : List.of(
                "/simulador/heladeras",
                "/simulador/notificaciones",
                "/%73imulador/heladeras",
                "/simulador/./heladeras")) {
            assertThat(desdeOtraMaquina(ruta).getStatusCode()).as(ruta).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(desdeOtraMaquina("/heladeras/../simulador/heladeras").getStatusCode().is2xxSuccessful())
                .isFalse();
    }

    /** Llamada con el token de Ana que no viene de esta PC (pasó por un proxy). */
    private ResponseEntity<String> desdeOtraMaquina(String ruta) {
        HttpHeaders headers = conToken("token-ana");
        headers.set("X-Forwarded-For", "203.0.113.7");
        return rest.exchange(URI.create("http://localhost:" + puerto + ruta),
                HttpMethod.GET, new HttpEntity<>(headers), String.class);
    }

    private void aceptarToken(String token, String uid, String email) throws Exception {
        FirebaseToken decodificado = mock(FirebaseToken.class);
        when(decodificado.getUid()).thenReturn(uid);
        when(decodificado.getEmail()).thenReturn(email);
        when(firebaseAuth.verifyIdToken(token)).thenReturn(decodificado);
    }

    private Number crearHeladera(String token, String nombre) {
        HttpHeaders headers = conToken(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> pedido = Map.of("nombre", nombre, "temperaturaMinima", 2.0, "temperaturaMaxima", 6.0);

        ResponseEntity<Map> respuesta = rest.exchange("/heladeras", HttpMethod.POST,
                new HttpEntity<>(pedido, headers), Map.class);

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        return (Number) respuesta.getBody().get("id");
    }

    private List<?> listar(String token) {
        return rest.exchange("/heladeras", HttpMethod.GET, new HttpEntity<>(conToken(token)), List.class).getBody();
    }

    private ResponseEntity<String> llamar(HttpMethod metodo, String ruta, String token) {
        return rest.exchange(ruta, metodo, new HttpEntity<>(conToken(token)), String.class);
    }

    private static HttpHeaders conToken(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    private static List<Object> ids(List<?> heladeras) {
        return heladeras.stream().<Object>map(heladera -> ((Map<?, ?>) heladera).get("id")).toList();
    }
}
