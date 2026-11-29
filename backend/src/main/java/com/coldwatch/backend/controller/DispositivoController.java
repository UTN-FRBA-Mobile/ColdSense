package com.coldwatch.backend.controller;

import com.coldwatch.backend.model.DispositivoEncontrado;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.DispositivoService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.coldwatch.backend.config.FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE;

/**
 * Endpoints:
 *   POST /dispositivos/busqueda   -> busca sensores nuevos (tarda unos segundos y siempre encuentra uno)
 *
 * Para vincular el sensor encontrado se crea la heladera con POST /heladeras enviando su "numeroSerie".
 * Solo lo puede vincular el usuario que hizo la búsqueda.
 */
@RestController
@RequestMapping("/dispositivos")
public class DispositivoController {

    private final DispositivoService service;

    public DispositivoController(DispositivoService service) {
        this.service = service;
    }

    @PostMapping("/busqueda")
    public List<DispositivoEncontrado> buscar(@RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return service.buscar(usuario);
    }
}
