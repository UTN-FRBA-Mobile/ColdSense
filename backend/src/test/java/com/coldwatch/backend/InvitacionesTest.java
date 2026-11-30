package com.coldwatch.backend;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Prueba por HTTP compartir una heladera: Carla invita a Dani por email, a Dani le llega
 * la notificación y, al aceptarla, ve la heladera (como no propia).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext
class InvitacionesTest {

    @Autowired
    private TestRestTemplate rest;

    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @BeforeEach
    void setUp() throws Exception {
        aceptarToken("token-carla", "uid-carla", "carla@coldsense.com");
        aceptarToken("token-dani", "uid-dani", "dani@coldsense.com");
        // Dani ya usó la app, así el backend lo conoce (sin Firebase real no hay otra forma de encontrarlo)
        llamar(HttpMethod.GET, "/heladeras", "token-dani", null);
    }

    @Test
    void invitarAceptarYVerLaHeladera() {
        Number id = crearHeladera("token-carla", "Heladera Carla");

        assertThat(invitar(id, "Dani@ColdSense.com").getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        // Otra vez mientras está pendiente: conflicto
        assertThat(invitar(id, "dani@coldsense.com").getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        List<Map<String, Object>> bandeja = bandeja("token-dani");
        Map<String, Object> invitacion = bandeja.get(0);
        assertThat(invitacion.get("tipo")).isEqualTo("INVITACION");
        assertThat(invitacion.get("leida")).isEqualTo(false);
        assertThat(invitacion.get("estadoInvitacion")).isEqualTo("PENDIENTE");
        assertThat((String) invitacion.get("texto")).contains("carla@coldsense.com", "Heladera Carla");

        // Antes de aceptar no la ve
        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-dani", null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);

        Number invitacionId = (Number) invitacion.get("invitacionId");
        assertThat(llamar(HttpMethod.POST, "/invitaciones/" + invitacionId + "/aceptar", "token-dani", null)
                .getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

        ResponseEntity<Map> heladera = rest.exchange("/heladeras/" + id, HttpMethod.GET,
                new HttpEntity<>(conToken("token-dani")), Map.class);
        assertThat(heladera.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(heladera.getBody().get("nombre")).isEqualTo("Heladera Carla");
        assertThat(heladera.getBody().get("propia")).isEqualTo(false);

        // Ya la ve: no se la puede volver a invitar, y Dani no la puede compartir
        assertThat(invitar(id, "dani@coldsense.com").getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(llamar(HttpMethod.POST, "/heladeras/" + id + "/invitaciones", "token-dani",
                Map.of("email", "carla@coldsense.com")).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // A Carla le avisan que aceptó
        assertThat(bandeja("token-carla").get(0).get("tipo")).isEqualTo("INVITACION_ACEPTADA");

        // Al abrir la campanita queda todo leído, y la invitación ya no está pendiente
        llamar(HttpMethod.POST, "/notificaciones/leidas", "token-dani", null);
        Map<String, Object> leida = bandeja("token-dani").get(0);
        assertThat(leida.get("leida")).isEqualTo(true);
        assertThat(leida.get("estadoInvitacion")).isEqualTo("ACEPTADA");

        // Si Dani la "elimina", solo deja de verla
        assertThat(llamar(HttpMethod.DELETE, "/heladeras/" + id, "token-dani", null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-dani", null).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(llamar(HttpMethod.GET, "/heladeras/" + id, "token-carla", null).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void erroresAlInvitar() {
        Number id = crearHeladera("token-carla", "Otra heladera");

        assertThat(invitar(id, "nadie@coldsense.com").getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
        assertThat(invitar(id, "carla@coldsense.com").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invitar(id, "no-es-un-email").getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(invitar(999_999, "dani@coldsense.com").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void sinNotificacionesLaBandejaEstaVacia() throws Exception {
        aceptarToken("token-eli", "uid-eli", "eli@coldsense.com");
        assertThat(bandeja("token-eli")).isEmpty();
    }

    private ResponseEntity<String> invitar(Number heladeraId, String email) {
        return llamar(HttpMethod.POST, "/heladeras/" + heladeraId + "/invitaciones", "token-carla",
                Map.of("email", email));
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> bandeja(String token) {
        return rest.exchange("/notificaciones", HttpMethod.GET, new HttpEntity<>(conToken(token)), List.class)
                .getBody();
    }

    private Number crearHeladera(String token, String nombre) {
        Map<String, Object> pedido = Map.of("nombre", nombre, "temperaturaMinima", 2.0, "temperaturaMaxima", 6.0);
        HttpHeaders headers = conToken(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> respuesta = rest.exchange("/heladeras", HttpMethod.POST,
                new HttpEntity<>(pedido, headers), Map.class);
        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(respuesta.getBody().get("propia")).isEqualTo(true);
        return (Number) respuesta.getBody().get("id");
    }

    private ResponseEntity<String> llamar(HttpMethod metodo, String ruta, String token, Object body) {
        HttpHeaders headers = conToken(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(ruta, metodo, new HttpEntity<>(body, headers), String.class);
    }

    private void aceptarToken(String token, String uid, String email) throws Exception {
        FirebaseToken decodificado = mock(FirebaseToken.class);
        when(decodificado.getUid()).thenReturn(uid);
        when(decodificado.getEmail()).thenReturn(email);
        when(firebaseAuth.verifyIdToken(token)).thenReturn(decodificado);
    }

    private static HttpHeaders conToken(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
