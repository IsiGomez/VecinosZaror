package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.EstadoReserva
import com.example.vecinoszaror.model.Recinto
import com.example.vecinoszaror.model.Reserva
import com.example.vecinoszaror.model.ReservaConDetalle
import com.example.vecinoszaror.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Las fechas van en milisegundos (epoch). */
data class SolicitudReservaDto(
    val recintoId: Long,
    val fechaHoraInicio: Long,
    val fechaHoraFin: Long,
    val motivo: String,
    val numeroAsistentes: Int
)

/** Cuerpo opcional de confirmar, rechazar y cancelar. */
data class ObservacionReservaDto(
    val observacion: String? = null
)

/** Datos mínimos del solicitante. */
data class SolicitanteDto(
    val id: Long,
    val nombre: String,
    val apellido: String,
    val rolNombre: String? = null
)

data class ReservaDto(
    val id: Long,
    val usuarioId: Long,
    val recintoId: Long,
    val fechaHoraInicio: Long,
    val fechaHoraFin: Long,
    val motivo: String,
    val numeroAsistentes: Int,
    val estado: String? = null,
    val montoTotal: Long? = 0,
    val gestionadaPorId: Long? = null,
    val observacion: String? = null,
    val fechaSolicitud: Long? = null,
    val solicitante: SolicitanteDto? = null,
    val recinto: RecintoDto? = null
)

/** Un estado que el backend mande y la app no conozca se trata como PENDIENTE. */
private fun String?.aEstadoReserva(): EstadoReserva =
    EstadoReserva.entries.firstOrNull { it.name == this } ?: EstadoReserva.PENDIENTE

fun ReservaDto.aReserva() = Reserva(
    id = id,
    usuarioId = usuarioId,
    recintoId = recintoId,
    fechaHoraInicio = fechaHoraInicio,
    fechaHoraFin = fechaHoraFin,
    motivo = motivo,
    numeroAsistentes = numeroAsistentes,
    estado = estado.aEstadoReserva(),
    montoTotal = montoTotal ?: 0,
    gestionadaPorId = gestionadaPorId,
    observacion = observacion,
    fechaSolicitud = fechaSolicitud ?: System.currentTimeMillis()
)

/** Arma la reserva con su solicitante y recinto solo para mostrarla */
fun ReservaDto.aDetalle(): ReservaConDetalle = ReservaConDetalle(
    reserva = aReserva(),
    solicitante = Usuario(
        id = usuarioId,
        nombre = solicitante?.nombre ?: "Vecino",
        apellido = solicitante?.apellido ?: "#$usuarioId",
        email = "",
        claveHash = "",
        rolId = 0
    ),
    recinto = recinto?.aRecinto() ?: Recinto(
        id = recintoId,
        nombre = "Recinto #$recintoId",
        descripcion = "",
        capacidadPersonas = numeroAsistentes,
        tarifaBase = 0
    )
)

interface ReservasApi {

    @POST("api/reservas")
    suspend fun solicitar(@Body solicitud: SolicitudReservaDto): Response<ReservaDto>

    @GET("api/reservas/mias")
    suspend fun misReservas(): Response<List<ReservaDto>>

    @GET("api/reservas")
    suspend fun todas(): Response<List<ReservaDto>>

    @GET("api/reservas/ocupacion")
    suspend fun disponibilidad(
        @Query("recintoId") recintoId: Long,
        @Query("desde") desde: Long,
        @Query("hasta") hasta: Long
    ): Response<List<ReservaDto>>

    @GET("api/reservas/{id}")
    suspend fun detalle(@Path("id") id: Long): Response<ReservaDto>

    @PUT("api/reservas/{id}/confirmar")
    suspend fun confirmar(@Path("id") id: Long, @Body cuerpo: ObservacionReservaDto): Response<ReservaDto>

    @PUT("api/reservas/{id}/rechazar")
    suspend fun rechazar(@Path("id") id: Long, @Body cuerpo: ObservacionReservaDto): Response<ReservaDto>

    @PUT("api/reservas/{id}/cancelar")
    suspend fun cancelar(@Path("id") id: Long, @Body cuerpo: ObservacionReservaDto): Response<ReservaDto>
}
