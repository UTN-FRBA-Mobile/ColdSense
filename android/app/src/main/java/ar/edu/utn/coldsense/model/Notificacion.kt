package ar.edu.utn.coldsense.model

import kotlinx.serialization.Serializable

/**
 * Una notificación de la campanita (GET /notificaciones). El texto ya viene armado del backend.
 *
 * @param tipo ALERTA, INVITACION o INVITACION_ACEPTADA
 * @param estadoInvitacion solo en las invitaciones: PENDIENTE, ACEPTADA o RECHAZADA
 */
@Serializable
data class Notificacion(
    val id: Long,
    val tipo: String,
    val titulo: String,
    val texto: String,
    val fecha: Long,
    val leida: Boolean,
    val heladeraId: Long? = null,
    val invitacionId: Long? = null,
    val estadoInvitacion: String? = null
) {
    val esInvitacion: Boolean get() = tipo == TIPO_INVITACION
    val invitacionPendiente: Boolean get() = esInvitacion && estadoInvitacion == ESTADO_PENDIENTE

    companion object {
        const val TIPO_ALERTA = "ALERTA"
        const val TIPO_INVITACION = "INVITACION"
        const val TIPO_INVITACION_ACEPTADA = "INVITACION_ACEPTADA"

        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_ACEPTADA = "ACEPTADA"
        const val ESTADO_RECHAZADA = "RECHAZADA"
    }
}

/** Body para invitar a alguien a una heladera (POST /heladeras/{id}/invitaciones). */
@Serializable
data class InvitacionRequest(
    val email: String
)
