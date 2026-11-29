package com.coldwatch.backend.dto;

import com.coldwatch.backend.model.Heladera;

/**
 * Heladera como la ve el simulador de sensores: con su dueño y a cuántos celulares les llegarían sus alertas.
 *
 * @param heladera  la heladera, igual que en GET /heladeras
 * @param usuario   email del dueño (o su uid si no tiene email)
 * @param celulares celulares registrados del dueño
 */
public record HeladeraSimulador(
        Heladera heladera,
        String usuario,
        int celulares
) {
}
