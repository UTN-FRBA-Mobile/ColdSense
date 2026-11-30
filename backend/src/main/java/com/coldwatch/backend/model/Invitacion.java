package com.coldwatch.backend.model;

/**
 * Invitación para ver una heladera de otro usuario. La acepta o la rechaza el invitado
 * desde las notificaciones de la app.
 *
 * @param de   dueño de la heladera, que manda la invitación
 * @param para usuario invitado
 */
public record Invitacion(
        Long id,
        Long heladeraId,
        String heladeraNombre,
        Usuario de,
        Usuario para,
        EstadoInvitacion estado
) {

    public enum EstadoInvitacion { PENDIENTE, ACEPTADA, RECHAZADA }

    public Invitacion conEstado(EstadoInvitacion nuevo) {
        return new Invitacion(id, heladeraId, heladeraNombre, de, para, nuevo);
    }
}
