package com.coldwatch.backend.dto;

/**
 * Respuesta de GET /notificaciones/estado (celulares del usuario) y de
 * GET /simulador/notificaciones (celulares de todos los usuarios).
 *
 * @param activadas true si están las credenciales de Firebase
 * @param celulares cantidad de celulares registrados para recibir alertas
 */
public record EstadoNotificaciones(
        boolean activadas,
        int celulares
) {
}
