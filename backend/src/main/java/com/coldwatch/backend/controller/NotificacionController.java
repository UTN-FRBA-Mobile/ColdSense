package com.coldwatch.backend.controller;

import com.coldwatch.backend.dto.EstadoNotificaciones;
import com.coldwatch.backend.dto.NotificacionVista;
import com.coldwatch.backend.dto.RegistroRequest;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.InvitacionService;
import com.coldwatch.backend.service.NotificacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.coldwatch.backend.config.FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE;

/**
 * Cada celular recibe las alertas de las heladeras del usuario que lo registró.
 * Además cada usuario tiene su bandeja de notificaciones (la campanita de la app).
 *
 * Endpoints:
 *   GET    /notificaciones                  -> la bandeja del usuario, la más nueva primero
 *   POST   /notificaciones/leidas           -> marca todas como leídas (204)
 *   POST   /notificaciones/registro         -> registra un celular (su fid de Firebase) para recibir alertas (204)
 *   DELETE /notificaciones/registro/{fid}   -> da de baja un celular al cerrar sesión (204)
 *   GET    /notificaciones/estado           -> si las push están activas y cuántos celulares tiene el usuario
 */
@RestController
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionService service;
    private final InvitacionService invitacionService;

    public NotificacionController(NotificacionService service, InvitacionService invitacionService) {
        this.service = service;
        this.invitacionService = invitacionService;
    }

    @GetMapping
    public List<NotificacionVista> bandeja(@RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return service.bandeja(usuario).stream()
                .map(notificacion -> new NotificacionVista(
                        notificacion.id(),
                        notificacion.tipo(),
                        notificacion.titulo(),
                        notificacion.texto(),
                        notificacion.fecha(),
                        notificacion.leida(),
                        notificacion.heladeraId(),
                        notificacion.invitacionId(),
                        invitacionService.estado(notificacion.invitacionId()).orElse(null)))
                .toList();
    }

    @PostMapping("/leidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLeidas(@RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.marcarLeidas(usuario);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registrarCelular(@Valid @RequestBody RegistroRequest request, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.registrarCelular(request.fid(), usuario);
    }

    @DeleteMapping("/registro/{fid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void darDeBaja(@PathVariable String fid, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.darDeBaja(fid, usuario);
    }

    @GetMapping("/estado")
    public EstadoNotificaciones estado(@RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return service.estado(usuario);
    }
}
