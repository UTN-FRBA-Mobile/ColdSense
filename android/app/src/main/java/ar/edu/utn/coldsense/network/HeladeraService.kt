package ar.edu.utn.coldsense.network

import ar.edu.utn.coldsense.model.Heladera
import ar.edu.utn.coldsense.model.HeladeraRequest
import ar.edu.utn.coldsense.model.InvitacionRequest
import ar.edu.utn.coldsense.model.Lectura
import ar.edu.utn.coldsense.model.ParametrosRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface HeladeraService {

    @GET("heladeras")
    suspend fun getHeladeras(): List<Heladera>

    @GET("heladeras/{id}")
    suspend fun getHeladera(@Path("id") id: Long): Heladera

    @GET("heladeras/{id}/lecturas")
    suspend fun getLecturas(@Path("id") id: Long, @Query("limit") limit: Int): List<Lectura>

    /** Lecturas con fecha >= desde (epoch en ms), más nueva primero. */
    @GET("heladeras/{id}/lecturas")
    suspend fun getLecturasDesde(@Path("id") id: Long, @Query("desde") desde: Long): List<Lectura>

    @POST("heladeras")
    suspend fun crearHeladera(@Body request: HeladeraRequest): Heladera

    @PUT("heladeras/{id}/parametros")
    suspend fun actualizarParametros(@Path("id") id: Long, @Body request: ParametrosRequest): Heladera

    /** El dueño la elimina; si es compartida, el usuario deja de verla. */
    @DELETE("heladeras/{id}")
    suspend fun eliminarHeladera(@Path("id") id: Long)

    /**
     * Invita a otro usuario a ver la heladera. Errores (HttpException):
     * 422 no existe ese usuario, 400 es uno mismo, 409 ya la ve o ya tiene una invitación pendiente.
     */
    @POST("heladeras/{id}/invitaciones")
    suspend fun invitar(@Path("id") id: Long, @Body request: InvitacionRequest)
}