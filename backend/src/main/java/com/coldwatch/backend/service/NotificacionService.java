package com.coldwatch.backend.service;

import com.coldwatch.backend.dto.EstadoNotificaciones;
import com.coldwatch.backend.model.EstadoHeladera;
import com.coldwatch.backend.model.Heladera;
import com.coldwatch.backend.model.Usuario;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.AndroidNotification;
import com.google.firebase.messaging.BatchResponse;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.SendResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manda push notifications con Firebase Cloud Messaging cuando una heladera
 * entra en alerta o pierde conexión. El texto se arma acá, así la app solo lo muestra.
 * Cada alerta les llega solo a los celulares del dueño de la heladera.
 */
@Service
public class NotificacionService {

    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    // Mismo id que el canal que crea la app (Notificaciones.kt)
    private static final String CANAL_ALERTAS = "alertas_temperatura";

    // ID de instalación de Firebase (fid) de cada celular registrado -> uid del usuario
    // que tiene la sesión abierta en ese celular
    private final Map<String, String> uidPorFid = new ConcurrentHashMap<>();

    // null en modo demo (sin credenciales de Firebase Admin)
    private final FirebaseMessaging firebaseMessaging;

    public NotificacionService(ObjectProvider<FirebaseMessaging> firebaseMessaging) {
        this.firebaseMessaging = firebaseMessaging.getIfAvailable();
    }

    /** Si el celular ya estaba registrado con otro usuario, pasa a recibir las alertas de este. */
    public void registrarCelular(String fid, Usuario usuario) {
        uidPorFid.put(fid, usuario.uid());
    }

    /** El celular cerró sesión: deja de recibir alertas en el momento. Solo lo da de baja su usuario. */
    public void darDeBaja(String fid, Usuario usuario) {
        uidPorFid.remove(fid, usuario.uid());
    }

    /** Si las push están activas y cuántos celulares tiene registrados este usuario. */
    public EstadoNotificaciones estado(Usuario usuario) {
        return new EstadoNotificaciones(firebaseMessaging != null, celularesDe(usuario));
    }

    /** Lo mismo, contando los celulares de todos los usuarios (para el simulador). */
    public EstadoNotificaciones estadoGeneral() {
        return new EstadoNotificaciones(firebaseMessaging != null, uidPorFid.size());
    }

    public int celularesDe(Usuario usuario) {
        return fidsDe(usuario).size();
    }

    /**
     * Avisa solo cuando la heladera pasa a un estado que requiere atención,
     * no en cada lectura (si ya estaba en alerta no vuelve a avisar).
     */
    public void notificarCambioDeEstado(EstadoHeladera anterior, Heladera heladera) {
        EstadoHeladera nuevo = heladera.estado();
        if (nuevo == anterior) {
            return;
        }

        switch (nuevo) {
            case ALERTA -> enviar(
                    heladera.nombre() + " en alerta",
                    "Marca " + formatear(heladera.temperaturaActual()) + " °C y el rango configurado es de "
                            + formatear(heladera.temperaturaMinima()) + " a "
                            + formatear(heladera.temperaturaMaxima()) + " °C.",
                    heladera
            );
            case SIN_CONEXION -> enviar(
                    heladera.nombre() + " sin conexión",
                    "El sensor dejó de enviar lecturas.",
                    heladera
            );
            case NORMAL -> {
                // Volver a la normalidad no requiere atención
            }
        }
    }

    private void enviar(String titulo, String texto, Heladera heladera) {
        if (firebaseMessaging == null) {
            log.info("Alerta sin enviar (modo demo, sin Firebase): {} - {}", titulo, texto);
            return;
        }

        List<String> destinatarios = fidsDe(heladera.usuario());
        if (destinatarios.isEmpty()) {
            log.info("Alerta sin enviar (ningún celular registrado de {}): {} - {}",
                    heladera.usuario().nombreVisible(), titulo, texto);
            return;
        }

        List<Message> mensajes = destinatarios.stream()
                .map(fid -> Message.builder()
                        .setFid(fid)
                        .setNotification(Notification.builder()
                                .setTitle(titulo)
                                .setBody(texto)
                                .build())
                        .setAndroidConfig(AndroidConfig.builder()
                                .setPriority(AndroidConfig.Priority.HIGH)
                                .setNotification(AndroidNotification.builder()
                                        .setChannelId(CANAL_ALERTAS)
                                        .build())
                                .build())
                        .putData("heladeraId", heladera.id().toString())
                        .build())
                .toList();

        try {
            BatchResponse respuesta = firebaseMessaging.sendEach(mensajes);
            log.info("Alerta enviada a {} de {} celulares: {}",
                    respuesta.getSuccessCount(), mensajes.size(), titulo);

            List<SendResponse> resultados = respuesta.getResponses();
            for (int i = 0; i < resultados.size(); i++) {
                FirebaseMessagingException error = resultados.get(i).getException();
                if (error == null) {
                    continue;
                }
                // El celular ya no está registrado (ej: desinstalaron la app), no tiene sentido seguir mandándole
                if (error.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    uidPorFid.remove(destinatarios.get(i));
                }
                log.warn("No se pudo enviar la alerta a un celular: {}", error.getMessage());
            }
        } catch (FirebaseMessagingException e) {
            log.error("No se pudo enviar la alerta: {}", e.getMessage());
        }
    }

    private List<String> fidsDe(Usuario usuario) {
        return uidPorFid.entrySet().stream()
                .filter(registro -> registro.getValue().equals(usuario.uid()))
                .map(Map.Entry::getKey)
                .toList();
    }

    /** 2.0 -> "2"  |  9.5 -> "9.5" (igual que formatLimite en la app) */
    private static String formatear(double valor) {
        return valor % 1.0 == 0.0
                ? String.valueOf((long) valor)
                : String.format(Locale.US, "%.1f", valor);
    }
}
