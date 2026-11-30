package ar.edu.utn.coldsense.network

import ar.edu.utn.coldsense.model.Notificacion
import ar.edu.utn.coldsense.model.RegistroRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface NotificacionService {

    @POST("notificaciones/registro")
    suspend fun registrarCelular(@Body request: RegistroRequest)

    @DELETE("notificaciones/registro/{fid}")
    suspend fun darDeBaja(@Path("fid") fid: String)

    /** La bandeja del usuario (la campanita), la más nueva primero. */
    @GET("notificaciones")
    suspend fun getNotificaciones(): List<Notificacion>

    /** Se abrió la campanita: todas quedan leídas. */
    @POST("notificaciones/leidas")
    suspend fun marcarLeidas()

    @POST("invitaciones/{id}/aceptar")
    suspend fun aceptarInvitacion(@Path("id") invitacionId: Long)

    @POST("invitaciones/{id}/rechazar")
    suspend fun rechazarInvitacion(@Path("id") invitacionId: Long)
}
