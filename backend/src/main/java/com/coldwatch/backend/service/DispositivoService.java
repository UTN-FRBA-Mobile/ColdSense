package com.coldwatch.backend.service;

import com.coldwatch.backend.model.DispositivoEncontrado;
import com.coldwatch.backend.model.Usuario;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simula la búsqueda de sensores que hace el bridge, como "Agregar lámpara" en Philips Hue:
 * el bridge encuentra los sensores a su alcance (ej: por Zigbee) y la app solo pide el resultado.
 * Los sensores encontrados quedan pendientes hasta que el usuario que los buscó los vincula a una heladera.
 */
@Service
public class DispositivoService {

    private static final String MODELO = "Sensor ColdSense T1";

    // Lo que tarda la búsqueda, para que en la app se vea el "Buscando..."
    private static final long DURACION_BUSQUEDA_MS = 3_000L;

    // Sensores encontrados que todavía no se vincularon (clave: número de serie)
    private final Map<String, Pendiente> pendientes = new ConcurrentHashMap<>();
    private final Random random = new Random();

    /** Sensor encontrado y el usuario que lo buscó (el único que lo puede vincular). */
    private record Pendiente(DispositivoEncontrado dispositivo, String uid) {
    }

    /**
     * Siempre encuentra un sensor nuevo, midiendo una temperatura típica de heladera (3 a 5 °C).
     */
    public List<DispositivoEncontrado> buscar(Usuario usuario) {
        esperar(DURACION_BUSQUEDA_MS);

        DispositivoEncontrado nuevo = new DispositivoEncontrado(
                nuevoNumeroSerie(),
                MODELO,
                Math.round((3 + random.nextDouble() * 2) * 10) / 10.0
        );
        pendientes.put(nuevo.numeroSerie(), new Pendiente(nuevo, usuario.uid()));
        return List.of(nuevo);
    }

    /**
     * Saca el sensor de los pendientes para vincularlo a una heladera.
     * Tira 404 si no apareció en una búsqueda de este usuario o si ya se vinculó.
     */
    public DispositivoEncontrado vincular(String numeroSerie, Usuario usuario) {
        Pendiente pendiente = pendientes.get(numeroSerie);

        // El que encontró otro usuario es como si no existiera
        if (pendiente == null || !pendiente.uid().equals(usuario.uid())
                || !pendientes.remove(numeroSerie, pendiente)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No hay un dispositivo pendiente con número de serie " + numeroSerie);
        }
        return pendiente.dispositivo();
    }

    /** "CS-" + 4 dígitos hexadecimales, ej: CS-4F2A */
    private String nuevoNumeroSerie() {
        String numeroSerie;
        do {
            numeroSerie = String.format("CS-%04X", random.nextInt(0x10000));
        } while (pendientes.containsKey(numeroSerie));
        return numeroSerie;
    }

    private void esperar(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
