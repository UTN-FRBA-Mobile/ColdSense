package com.coldwatch.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/**
 * Misma estructura que Heladera.kt en la app Android (el dueño no viaja en el JSON).
 *
 * {
 *   "id": 1,
 *   "nombre": "Heladera Cocina",
 *   "temperaturaActual": 4.2,          // null => "Sin conexión"
 *   "temperaturaMinima": 2.0,
 *   "temperaturaMaxima": 6.0,
 *   "bateria": 80,                     // % (puede ser null)
 *   "ultimaLectura": 1759598520000,    // epoch en milisegundos (puede ser null)
 *   "intervaloLecturaMinutos": 10,
 *   "ssidWifi": "Red de casa"          // puede ser null
 * }
 */
public record Heladera(
        Long id,
        @JsonIgnore Usuario usuario,
        String nombre,
        Double temperaturaActual,
        double temperaturaMinima,
        double temperaturaMaxima,
        Integer bateria,
        Long ultimaLectura,
        int intervaloLecturaMinutos,
        String ssidWifi
) {

    public Heladera conId(Long nuevoId) {
        return new Heladera(nuevoId, usuario, nombre, temperaturaActual, temperaturaMinima,
                temperaturaMaxima, bateria, ultimaLectura, intervaloLecturaMinutos, ssidWifi);
    }

    public Heladera conLectura(Double temperatura, Long fecha) {
        return new Heladera(id, usuario, nombre, temperatura, temperaturaMinima,
                temperaturaMaxima, bateria, fecha, intervaloLecturaMinutos, ssidWifi);
    }

    public Heladera conParametros(String nuevoNombre, double minima, double maxima, int intervalo) {
        return new Heladera(id, usuario, nuevoNombre, temperaturaActual, minima,
                maxima, bateria, ultimaLectura, intervalo, ssidWifi);
    }

    public boolean esDe(Usuario otro) {
        return usuario.uid().equals(otro.uid());
    }

    /** Misma regla que calcularEstado() en la app Android. */
    public EstadoHeladera estado() {
        if (temperaturaActual == null) {
            return EstadoHeladera.SIN_CONEXION;
        }
        return temperaturaActual < temperaturaMinima || temperaturaActual > temperaturaMaxima
                ? EstadoHeladera.ALERTA
                : EstadoHeladera.NORMAL;
    }
}
