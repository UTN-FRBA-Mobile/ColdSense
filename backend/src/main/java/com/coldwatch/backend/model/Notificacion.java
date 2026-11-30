package com.coldwatch.backend.model;

/**
 * Notificación de la bandeja de un usuario (la campanita de la app). Las que tienen
 * push también se mandan al celular, pero quedan acá aunque la push no llegue.
 *
 * @param uid          a quién le llegó
 * @param heladeraId   heladera de la que habla (puede ser null)
 * @param invitacionId solo en las de tipo INVITACION
 */
public record Notificacion(
        Long id,
        String uid,
        Tipo tipo,
        String titulo,
        String texto,
        long fecha,
        boolean leida,
        Long heladeraId,
        Long invitacionId
) {

    public enum Tipo { ALERTA, INVITACION, INVITACION_ACEPTADA }

    public Notificacion marcadaLeida() {
        return new Notificacion(id, uid, tipo, titulo, texto, fecha, true, heladeraId, invitacionId);
    }
}
