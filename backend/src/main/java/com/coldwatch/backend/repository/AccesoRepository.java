package com.coldwatch.backend.repository;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Usuarios invitados a cada heladera (además del dueño). En memoria, como el resto.
 */
@Repository
public class AccesoRepository {

    // id de heladera -> uids de los invitados que aceptaron
    private final Map<Long, Set<String>> invitados = new ConcurrentHashMap<>();

    public void agregar(Long heladeraId, String uid) {
        invitados.computeIfAbsent(heladeraId, id -> ConcurrentHashMap.newKeySet()).add(uid);
    }

    public void quitar(Long heladeraId, String uid) {
        Set<String> deLaHeladera = invitados.get(heladeraId);
        if (deLaHeladera != null) {
            deLaHeladera.remove(uid);
        }
    }

    public boolean tieneAcceso(Long heladeraId, String uid) {
        return invitados.getOrDefault(heladeraId, Set.of()).contains(uid);
    }

    public List<String> invitadosDe(Long heladeraId) {
        return List.copyOf(invitados.getOrDefault(heladeraId, Set.of()));
    }

    public void eliminarHeladera(Long heladeraId) {
        invitados.remove(heladeraId);
    }
}
