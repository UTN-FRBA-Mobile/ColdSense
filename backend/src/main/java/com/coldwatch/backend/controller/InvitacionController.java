package com.coldwatch.backend.controller;

import com.coldwatch.backend.dto.InvitacionRequest;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.InvitacionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import static com.coldwatch.backend.config.FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE;

/**
 * Compartir una heladera con otro usuario.
 *
 * Endpoints:
 *   POST /heladeras/{id}/invitaciones   -> invita por email (204). 422 si el email no es de ningún usuario
 *   POST /invitaciones/{id}/aceptar     -> el invitado pasa a ver la heladera (204)
 *   POST /invitaciones/{id}/rechazar    -> (204)
 */
@RestController
public class InvitacionController {

    private final InvitacionService service;

    public InvitacionController(InvitacionService service) {
        this.service = service;
    }

    @PostMapping("/heladeras/{id}/invitaciones")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void invitar(@PathVariable Long id, @Valid @RequestBody InvitacionRequest request,
                        @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.invitar(id, request.email(), usuario);
    }

    @PostMapping("/invitaciones/{id}/aceptar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void aceptar(@PathVariable Long id, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.aceptar(id, usuario);
    }

    @PostMapping("/invitaciones/{id}/rechazar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rechazar(@PathVariable Long id, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.rechazar(id, usuario);
    }
}
