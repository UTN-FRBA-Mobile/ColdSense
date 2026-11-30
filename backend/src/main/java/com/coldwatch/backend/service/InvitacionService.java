package com.coldwatch.backend.service;

import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.model.Invitacion;
import com.coldwatch.backend.model.Invitacion.EstadoInvitacion;
import com.coldwatch.backend.model.Notificacion;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.repository.AccesoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * El dueño de una heladera invita a otro usuario por su email. Al invitado le llega una
 * notificación (y una push) y, si la acepta, pasa a ver la heladera y a recibir sus alertas.
 */
@Service
public class InvitacionService {

    private final Map<Long, Invitacion> invitaciones = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(0);

    private final HeladeraService heladeraService;
    private final UsuarioService usuarioService;
    private final AccesoRepository accesoRepository;
    private final NotificacionService notificacionService;

    public InvitacionService(HeladeraService heladeraService, UsuarioService usuarioService,
                             AccesoRepository accesoRepository, NotificacionService notificacionService) {
        this.heladeraService = heladeraService;
        this.usuarioService = usuarioService;
        this.accesoRepository = accesoRepository;
        this.notificacionService = notificacionService;
    }

    /**
     * Errores que la app distingue por el código:
     *   404 la heladera no existe o no es del usuario
     *   422 no hay ningún usuario con ese email
     *   400 se quiere invitar a sí mismo
     *   409 el invitado ya la ve o ya tiene una invitación pendiente
     */
    public Invitacion invitar(Long heladeraId, String email, Usuario de) {
        Heladera heladera = heladeraService.obtenerPropia(heladeraId, de);

        Usuario para = usuarioService.buscarPorEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "No existe ningún usuario con el email " + email.trim()));

        if (para.uid().equals(de.uid())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No te podés invitar a vos mismo");
        }
        if (accesoRepository.tieneAcceso(heladeraId, para.uid())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, para.nombreVisible() + " ya ve esta heladera");
        }
        boolean yaInvitado = invitaciones.values().stream().anyMatch(invitacion ->
                invitacion.heladeraId().equals(heladeraId)
                        && invitacion.para().uid().equals(para.uid())
                        && invitacion.estado() == EstadoInvitacion.PENDIENTE);
        if (yaInvitado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, para.nombreVisible() + " ya tiene una invitación pendiente");
        }

        Invitacion invitacion = new Invitacion(idGenerator.incrementAndGet(), heladeraId, heladera.nombre(),
                de, para, EstadoInvitacion.PENDIENTE);
        invitaciones.put(invitacion.id(), invitacion);

        notificacionService.avisar(para.uid(), Notificacion.Tipo.INVITACION,
                "Te invitaron a una heladera",
                de.nombreVisible() + " te invitó a ver \"" + heladera.nombre() + "\".",
                heladeraId, invitacion.id());
        return invitacion;
    }

    public void aceptar(Long id, Usuario usuario) {
        Invitacion invitacion = responder(id, usuario, EstadoInvitacion.ACEPTADA);
        accesoRepository.agregar(invitacion.heladeraId(), usuario.uid());

        notificacionService.avisar(invitacion.de().uid(), Notificacion.Tipo.INVITACION_ACEPTADA,
                "Invitación aceptada",
                usuario.nombreVisible() + " ya puede ver \"" + invitacion.heladeraNombre() + "\".",
                invitacion.heladeraId(), null);
    }

    public void rechazar(Long id, Usuario usuario) {
        responder(id, usuario, EstadoInvitacion.RECHAZADA);
    }

    /** Estado actual de una invitación (para mostrar los botones o no en la notificación). */
    public Optional<EstadoInvitacion> estado(Long id) {
        return Optional.ofNullable(id)
                .map(invitaciones::get)
                .map(Invitacion::estado);
    }

    private Invitacion responder(Long id, Usuario usuario, EstadoInvitacion nuevo) {
        Invitacion invitacion = Optional.ofNullable(invitaciones.get(id))
                .filter(encontrada -> encontrada.para().uid().equals(usuario.uid()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la invitación " + id));

        if (invitacion.estado() != EstadoInvitacion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La invitación ya fue respondida");
        }

        // Si el dueño eliminó la heladera mientras tanto, no se puede aceptar (404)
        if (nuevo == EstadoInvitacion.ACEPTADA) {
            heladeraService.obtenerPropia(invitacion.heladeraId(), invitacion.de());
        }

        Invitacion respondida = invitacion.conEstado(nuevo);
        invitaciones.put(id, respondida);
        return respondida;
    }
}
