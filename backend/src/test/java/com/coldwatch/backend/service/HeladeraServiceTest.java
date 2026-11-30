package com.coldwatch.backend.service;

import com.coldwatch.backend.dto.HeladeraRequest;
import com.coldwatch.backend.dto.ParametrosRequest;
import com.coldwatch.backend.model.DispositivoEncontrado;
import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.repository.AccesoRepository;
import com.coldwatch.backend.repository.HeladeraRepository;
import com.coldwatch.backend.repository.LecturaRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HeladeraServiceTest {

    private static final Usuario ANA = new Usuario("uid-ana", "ana@coldsense.com");
    private static final Usuario BETO = new Usuario("uid-beto", "beto@coldsense.com");

    private HeladeraService service;
    private DispositivoService dispositivoService;

    @BeforeEach
    void setUp() {
        // Sin FirebaseMessaging, como en modo demo: las alertas solo se loguean
        NotificacionService notificacionService = new NotificacionService(
                new StaticListableBeanFactory().getBeanProvider(FirebaseMessaging.class));
        dispositivoService = new DispositivoService();
        service = new HeladeraService(new HeladeraRepository(), new LecturaRepository(), new AccesoRepository(),
                dispositivoService, notificacionService);
    }

    @Test
    void cadaUsuarioVeSoloSusHeladeras() {
        Heladera deAna = service.crear(pedido("Heladera Ana", null), ANA);
        Heladera deBeto = service.crear(pedido("Heladera Beto", null), BETO);

        assertThat(service.listar(ANA)).containsExactly(deAna);
        assertThat(service.listar(BETO)).containsExactly(deBeto);
        assertThat(service.obtener(deAna.id(), ANA)).isEqualTo(deAna);
    }

    @Test
    void laHeladeraDeOtroUsuarioEsComoSiNoExistiera() {
        Long id = service.crear(pedido("Heladera Ana", 4.0), ANA).id();
        ParametrosRequest parametros = new ParametrosRequest(0.0, 10.0, 5);

        assertNoEncontrada(() -> service.obtener(id, BETO));
        assertNoEncontrada(() -> service.ultimasLecturas(id, 10, BETO));
        assertNoEncontrada(() -> service.lecturasDesde(id, 0, BETO));
        assertNoEncontrada(() -> service.actualizar(id, pedido("Robada", null), BETO));
        assertNoEncontrada(() -> service.actualizarParametros(id, parametros, BETO));
        assertNoEncontrada(() -> service.registrarLectura(id, 20.0, BETO));
        assertNoEncontrada(() -> service.eliminar(id, BETO));

        // A la de Ana no le pasó nada
        Heladera intacta = service.obtener(id, ANA);
        assertThat(intacta.nombre()).isEqualTo("Heladera Ana");
        assertThat(intacta.temperaturaActual()).isEqualTo(4.0);
        assertThat(service.ultimasLecturas(id, 10, ANA)).hasSize(1);
    }

    @Test
    void elSimuladorVeYMandaLecturasATodas() {
        Heladera deAna = service.crear(pedido("Heladera Ana", null), ANA);
        service.crear(pedido("Heladera Beto", null), BETO);

        assertThat(service.listarTodas()).hasSize(2);

        Heladera conLectura = service.registrarLecturaDelSensor(deAna.id(), 9.5);
        assertThat(conLectura.temperaturaActual()).isEqualTo(9.5);
        assertThat(conLectura.esDe(ANA)).isTrue();
    }

    @Test
    void soloQuienBuscoElSensorLoPuedeVincular() {
        DispositivoEncontrado sensor = dispositivoService.buscar(ANA).get(0);

        assertNoEncontrada(() -> service.crear(pedido("Heladera Beto", null, sensor.numeroSerie()), BETO));

        Heladera vinculada = service.crear(pedido("Heladera Ana", null, sensor.numeroSerie()), ANA);
        assertThat(vinculada.esDe(ANA)).isTrue();
        assertThat(vinculada.temperaturaActual()).isEqualTo(sensor.temperaturaActual());
        assertThat(service.listar(BETO)).isEmpty();
    }

    @Test
    void guardaElSsidConfiguradoPeroNoLaClaveWifi() {
        DispositivoEncontrado sensor = dispositivoService.buscar(ANA).get(0);
        HeladeraRequest request = new HeladeraRequest(
                "Heladera Ana", null, 2.0, 6.0, 10, sensor.numeroSerie(),
                "  Red de casa  ", "clave-secreta"
        );

        Heladera heladera = service.crear(request, ANA);

        assertThat(heladera.ssidWifi()).isEqualTo("Red de casa");
        assertThat(heladera.toString()).doesNotContain("clave-secreta");
    }

    private static HeladeraRequest pedido(String nombre, Double temperatura) {
        return pedido(nombre, temperatura, null);
    }

    private static HeladeraRequest pedido(String nombre, Double temperatura, String numeroSerie) {
        return new HeladeraRequest(nombre, temperatura, 2.0, 6.0, 10, numeroSerie);
    }

    private static void assertNoEncontrada(Runnable accion) {
        assertThatThrownBy(accion::run)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
