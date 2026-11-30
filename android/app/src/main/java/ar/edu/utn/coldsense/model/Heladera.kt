package ar.edu.utn.coldsense.model

import kotlinx.serialization.Serializable

@Serializable
data class Heladera(
    val id: Long,
    val nombre: String,
    val temperaturaActual: Double?,
    val temperaturaMinima: Double,
    val temperaturaMaxima: Double,
    val bateria: Int? = null,
    val ultimaLectura: Long? = null,
    val intervaloLecturaMinutos: Int = 10,
    val ssidWifi: String? = null,
    // false si es de otro usuario que la compartió (no se puede compartir ni eliminar, solo dejar de ver)
    val propia: Boolean = true
)
