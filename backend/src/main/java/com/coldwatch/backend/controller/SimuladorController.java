package com.coldwatch.backend.controller;

import com.coldwatch.backend.dto.EstadoNotificaciones;
import com.coldwatch.backend.dto.HeladeraSimulador;
import com.coldwatch.backend.dto.TemperaturaRequest;
import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.service.HeladeraService;
import com.coldwatch.backend.service.NotificacionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Lo que usa el simulador de sensores (index.html). Hace de bridge: ve las heladeras de todos los usuarios,
 * por eso solo se puede usar desde esta PC (ver config/SimuladorConfig).
 *
 * Endpoints:
 *   GET /simulador/heladeras                    -> las heladeras de todos, con su dueño
 *   PUT /simulador/heladeras/{id}/temperatura   -> lectura del sensor (push al dueño si entra en alerta o pierde conexión)
 *   GET /simulador/notificaciones               -> si las push están activas y cuántos celulares hay en total
 */
@RestController
@RequestMapping("/simulador")
public class SimuladorController {

    private final HeladeraService heladeraService;
    private final NotificacionService notificacionService;

    public SimuladorController(HeladeraService heladeraService, NotificacionService notificacionService) {
        this.heladeraService = heladeraService;
        this.notificacionService = notificacionService;
    }

    @GetMapping("/heladeras")
    public List<HeladeraSimulador> heladeras() {
        return heladeraService.listarTodas().stream()
                .map(this::paraSimulador)
                .toList();
    }

    @PutMapping("/heladeras/{id}/temperatura")
    public HeladeraSimulador registrarLectura(@PathVariable Long id, @RequestBody TemperaturaRequest request) {
        return paraSimulador(heladeraService.registrarLecturaDelSensor(id, request.temperatura()));
    }

    @GetMapping("/notificaciones")
    public EstadoNotificaciones notificaciones() {
        return notificacionService.estadoGeneral();
    }

    private HeladeraSimulador paraSimulador(Heladera heladera) {
        return new HeladeraSimulador(
                heladera,
                heladera.usuario().nombreVisible(),
                notificacionService.celularesDe(heladera.usuario())
        );
    }
}
