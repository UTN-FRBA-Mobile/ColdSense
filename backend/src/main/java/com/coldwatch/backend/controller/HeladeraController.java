package com.coldwatch.backend.controller;

import com.coldwatch.backend.dto.HeladeraRequest;
import com.coldwatch.backend.dto.HeladeraVista;
import com.coldwatch.backend.dto.ParametrosRequest;
import com.coldwatch.backend.dto.TemperaturaRequest;
import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.model.Lectura;
import com.coldwatch.backend.model.Usuario;
import com.coldwatch.backend.service.HeladeraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.coldwatch.backend.config.FirebaseAuthenticationFilter.USUARIO_ATTRIBUTE;

/**
 * Cada usuario ve sus heladeras y las que le compartieron: la de otro usuario responde 404.
 * Cada heladera viaja con "propia" (false si es compartida).
 *
 * Endpoints:
 *   GET    /heladeras                          -> lista las del usuario
 *   GET    /heladeras/{id}                     -> una heladera
 *   GET    /heladeras/{id}/lecturas?limit=5    -> últimas lecturas (más nueva primero)
 *   GET    /heladeras/{id}/lecturas?desde=ms   -> lecturas desde esa fecha (más nueva primero, para el gráfico)
 *   POST   /heladeras                          -> crea una heladera (201). Con "numeroSerie" vincula un sensor encontrado
 *   PUT    /heladeras/{id}                     -> modifica nombre / límites / intervalo
 *   PUT    /heladeras/{id}/parametros          -> modifica límites e intervalo (pantalla Editar parámetros)
 *   PUT    /heladeras/{id}/temperatura         -> simula una lectura del sensor (push si entra en alerta o pierde conexión)
 *   DELETE /heladeras/{id}                     -> elimina la heladera y su historial (204)
 */
@RestController
@RequestMapping("/heladeras")
public class HeladeraController {

    private final HeladeraService service;

    public HeladeraController(HeladeraService service) {
        this.service = service;
    }

    @GetMapping
    public List<HeladeraVista> listar(@RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return service.listar(usuario).stream()
                .map(heladera -> vista(heladera, usuario))
                .toList();
    }

    @GetMapping("/{id}")
    public HeladeraVista obtener(@PathVariable Long id, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return vista(service.obtener(id, usuario), usuario);
    }

    @GetMapping("/{id}/lecturas")
    public List<Lectura> lecturas(@PathVariable Long id,
                                  @RequestParam(defaultValue = "10") int limit,
                                  @RequestParam(required = false) Long desde,
                                  @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        if (desde != null) {
            return service.lecturasDesde(id, desde, usuario);
        }
        return service.ultimasLecturas(id, limit, usuario);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HeladeraVista crear(@Valid @RequestBody HeladeraRequest request, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return vista(service.crear(request, usuario), usuario);
    }

    @PutMapping("/{id}")
    public HeladeraVista actualizar(@PathVariable Long id, @Valid @RequestBody HeladeraRequest request,
                                    @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return vista(service.actualizar(id, request, usuario), usuario);
    }

    @PutMapping("/{id}/parametros")
    public HeladeraVista actualizarParametros(@PathVariable Long id, @Valid @RequestBody ParametrosRequest request,
                                              @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return vista(service.actualizarParametros(id, request, usuario), usuario);
    }

    @PutMapping("/{id}/temperatura")
    public HeladeraVista registrarLectura(@PathVariable Long id, @RequestBody TemperaturaRequest request,
                                          @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        return vista(service.registrarLectura(id, request.temperatura(), usuario), usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @RequestAttribute(USUARIO_ATTRIBUTE) Usuario usuario) {
        service.eliminar(id, usuario);
    }

    private static HeladeraVista vista(Heladera heladera, Usuario usuario) {
        return new HeladeraVista(heladera, heladera.esDe(usuario));
    }
}
