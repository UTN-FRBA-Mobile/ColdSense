package com.coldwatch.backend.dto;

import com.coldwatch.backend.model.Invitacion;
import com.coldwatch.backend.model.Notificacion;

/**
 * Una notificación como la recibe la app (GET /notificaciones).
 *
 * @param estadoInvitacion solo en las invitaciones: PENDIENTE muestra los botones Aceptar / Rechazar
 */
public record NotificacionVista(
        Long id,
        Notificacion.Tipo tipo,
        String titulo,
        String texto,
        long fecha,
        boolean leida,
        Long heladeraId,
        Long invitacionId,
        Invitacion.EstadoInvitacion estadoInvitacion
) {
}
