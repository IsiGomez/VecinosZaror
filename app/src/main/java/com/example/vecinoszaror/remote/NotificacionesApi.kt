package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.Destinatario
import com.example.vecinoszaror.model.TipoNotificacion
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class NotificacionDto(
    val id: Long,
    val tipo: TipoNotificacion? = null,
    val titulo: String,
    val mensaje: String,
    val reservaId: Long? = null,
    val leida: Boolean? = false,
    val fechaCreacion: Long
)

data class AvisoRequestDto(
    val titulo: String,
    val mensaje: String,
    val destinatario: Destinatario
)

/** A cuántas personas llegó el aviso. */
data class AvisoEnviadoDto(val enviados: Int? = null)

data class CantidadDto(val total: Long? = null)

interface NotificacionesApi {

    @GET("api/notificaciones")
    suspend fun listar(): Response<List<NotificacionDto>>

    @GET("api/notificaciones/no-leidas/cantidad")
    suspend fun cantidadNoLeidas(): Response<CantidadDto>

    @PUT("api/notificaciones/{id}/leida")
    suspend fun marcarLeida(@Path("id") id: Long): Response<Unit>

    @PUT("api/notificaciones/leidas")
    suspend fun marcarTodasLeidas(): Response<CantidadDto>

    @POST("api/notificaciones/avisos")
    suspend fun enviarAviso(@Body aviso: AvisoRequestDto): Response<AvisoEnviadoDto>
}
