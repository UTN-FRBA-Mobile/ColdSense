package com.coldwatch.backend.service;

import com.coldwatch.backend.dto.HeladeraRequest;
import com.coldwatch.backend.dto.ParametrosRequest;
import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.model.Lectura;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.repository.AccesoRepository;
import com.coldwatch.backend.repository.HeladeraRepository;
import com.coldwatch.backend.repository.LecturaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/**
 * Cada usuario ve y modifica solo sus heladeras y las que le compartieron (aceptó la invitación):
 * la de otro usuario responde 404, como si no existiera. Compartir y eliminar es solo del dueño;
 * si un invitado la "elimina", deja de verla.
 * El simulador de sensores usa listarTodas y registrarLecturaDelSensor, que no miran el dueño.
 */
@Service
public class HeladeraService {

    private static final int INTERVALO_DEFAULT = 10;
    private static final int BATERIA_INICIAL = 100;
    private static final int MAX_LECTURAS = 100;
    private static final int MAX_LECTURAS_PERIODO = 10_000;

    private final HeladeraRepository heladeraRepository;
    private final LecturaRepository lecturaRepository;
    private final AccesoRepository accesoRepository;
    private final DispositivoService dispositivoService;
    private final NotificacionService notificacionService;

    public HeladeraService(HeladeraRepository heladeraRepository, LecturaRepository lecturaRepository,
                           AccesoRepository accesoRepository,
                           DispositivoService dispositivoService, NotificacionService notificacionService) {
        this.heladeraRepository = heladeraRepository;
        this.lecturaRepository = lecturaRepository;
        this.accesoRepository = accesoRepository;
        this.dispositivoService = dispositivoService;
        this.notificacionService = notificacionService;
    }

    /** Las del usuario y las que le compartieron. */
    public List<Heladera> listar(Usuario usuario) {
        return heladeraRepository.findAll().stream()
                .filter(heladera -> puedeVer(heladera, usuario))
                .toList();
    }

    /** Las de todos los usuarios (para el simulador). */
    public List<Heladera> listarTodas() {
        return heladeraRepository.findAll();
    }

    /** Una heladera del usuario o compartida con él. */
    public Heladera obtener(Long id, Usuario usuario) {
        return heladeraRepository.findById(id)
                .filter(heladera -> puedeVer(heladera, usuario))
                .orElseThrow(() -> noEncontrada(id));
    }

    /** Solo si el usuario es el dueño (para compartirla). Una compartida también responde 404. */
    public Heladera obtenerPropia(Long id, Usuario usuario) {
        return heladeraRepository.findById(id)
                .filter(heladera -> heladera.esDe(usuario))
                .orElseThrow(() -> noEncontrada(id));
    }

    /** El dueño y los invitados: a todos les llegan las alertas. */
    public List<String> usuariosDe(Heladera heladera) {
        List<String> uids = new ArrayList<>();
        uids.add(heladera.usuario().uid());
        uids.addAll(accesoRepository.invitadosDe(heladera.id()));
        return uids;
    }

    private boolean puedeVer(Heladera heladera, Usuario usuario) {
        return heladera.esDe(usuario) || accesoRepository.tieneAcceso(heladera.id(), usuario.uid());
    }

    public List<Lectura> ultimasLecturas(Long id, int limite, Usuario usuario) {
        obtener(id, usuario); // tira 404 si no existe o es de otro usuario
        int limiteSeguro = Math.max(1, Math.min(limite, MAX_LECTURAS));
        return lecturaRepository.ultimas(id, limiteSeguro);
    }

    /**
     * Lecturas de un período (para el gráfico). Un mes con lecturas cada 10 min son ~4300.
     */
    public List<Lectura> lecturasDesde(Long id, long desde, Usuario usuario) {
        obtener(id, usuario); // tira 404 si no existe o es de otro usuario
        return lecturaRepository.desde(id, desde, MAX_LECTURAS_PERIODO);
    }

    public Heladera crear(HeladeraRequest request, Usuario usuario) {
        // Si se vincula un sensor encontrado, la primera lectura es la que está midiendo
        Double temperatura = request.temperaturaActual();
        if (request.numeroSerie() != null) {
            temperatura = dispositivoService.vincular(request.numeroSerie(), usuario).temperaturaActual();
        }

        Long fecha = temperatura != null ? System.currentTimeMillis() : null;
        int intervalo = request.intervaloLecturaMinutos() != null
                ? request.intervaloLecturaMinutos()
                : INTERVALO_DEFAULT;
        // El simulador solo conserva el SSID para mostrarlo; no persiste la contraseña recibida.
        String ssidWifi = request.ssidWifi() == null || request.ssidWifi().isBlank()
                ? null
                : request.ssidWifi().trim();

        Heladera nueva = heladeraRepository.save(new Heladera(
                null,
                usuario,
                request.nombre().trim(),
                temperatura,
                request.temperaturaMinima(),
                request.temperaturaMaxima(),
                BATERIA_INICIAL,
                fecha,
                intervalo,
                ssidWifi
        ));

        if (fecha != null) {
            lecturaRepository.agregar(nueva.id(), new Lectura(fecha, temperatura));
        }
        return nueva;
    }

    /**
     * Modifica nombre, límites e intervalo. La temperatura se cambia con registrarLectura.
     */
    public Heladera actualizar(Long id, HeladeraRequest request, Usuario usuario) {
        Heladera actual = obtener(id, usuario);
        int intervalo = request.intervaloLecturaMinutos() != null
                ? request.intervaloLecturaMinutos()
                : actual.intervaloLecturaMinutos();

        return heladeraRepository.save(actual.conParametros(
                request.nombre().trim(),
                request.temperaturaMinima(),
                request.temperaturaMaxima(),
                intervalo
        ));
    }

    public Heladera actualizarParametros(Long id, ParametrosRequest request, Usuario usuario) {
        Heladera actual = obtener(id, usuario);

        return heladeraRepository.save(actual.conParametros(
                actual.nombre(),
                request.temperaturaMinima(),
                request.temperaturaMaxima(),
                request.intervaloLecturaMinutos()
        ));
    }

    /**
     * Simula una lectura del sensor de una heladera del usuario. Con temperatura null se simula
     * una desconexión (se conserva la fecha de la última lectura válida).
     */
    public Heladera registrarLectura(Long id, Double temperatura, Usuario usuario) {
        return registrarLectura(obtener(id, usuario), temperatura);
    }

    /** Lectura que manda el sensor desde el simulador: la heladera puede ser de cualquier usuario. */
    public Heladera registrarLecturaDelSensor(Long id, Double temperatura) {
        Heladera actual = heladeraRepository.findById(id)
                .orElseThrow(() -> noEncontrada(id));
        return registrarLectura(actual, temperatura);
    }

    private Heladera registrarLectura(Heladera actual, Double temperatura) {
        Long id = actual.id();
        Heladera nueva;

        if (temperatura == null) {
            nueva = heladeraRepository.save(actual.conLectura(null, actual.ultimaLectura()));
        } else {
            long ahora = System.currentTimeMillis();
            lecturaRepository.agregar(id, new Lectura(ahora, temperatura));
            nueva = heladeraRepository.save(actual.conLectura(temperatura, ahora));
        }

        // Push si entró en alerta o perdió conexión
        notificacionService.notificarCambioDeEstado(actual.estado(), nueva, usuariosDe(nueva));
        return nueva;
    }

    /** El dueño la elimina con todo su historial; un invitado solo deja de verla. */
    public void eliminar(Long id, Usuario usuario) {
        Heladera heladera = obtener(id, usuario); // tira 404 si no existe o no la puede ver
        if (!heladera.esDe(usuario)) {
            accesoRepository.quitar(id, usuario.uid());
            return;
        }
        if (!heladeraRepository.deleteById(id)) {
            throw noEncontrada(id);
        }
        lecturaRepository.eliminarTodas(id);
        accesoRepository.eliminarHeladera(id);
    }

    private ResponseStatusException noEncontrada(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe la heladera con id " + id);
    }
}
