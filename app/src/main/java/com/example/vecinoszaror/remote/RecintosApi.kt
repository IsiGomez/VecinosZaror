package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.Recinto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class RecintoDto(
    val id: Long? = null,
    val nombre: String,
    val descripcion: String? = null,
    val capacidadPersonas: Int,
    val tarifaBase: Long,
    val activo: Boolean = true
)

fun RecintoDto.aRecinto() = Recinto(
    id = id ?: 0,
    nombre = nombre,
    descripcion = descripcion ?: "",
    capacidadPersonas = capacidadPersonas,
    tarifaBase = tarifaBase,
    activo = activo
)

fun Recinto.aDto() = RecintoDto(
    id = id.takeIf { it != 0L },
    nombre = nombre,
    descripcion = descripcion,
    capacidadPersonas = capacidadPersonas,
    tarifaBase = tarifaBase,
    activo = activo
)

interface RecintosApi {
    @GET("api/recintos")
    suspend fun listar(): List<RecintoDto>

    @POST("api/recintos")
    suspend fun crear(@Body recinto: RecintoDto): Response<RecintoDto>

    @PUT("api/recintos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body recinto: RecintoDto): Response<RecintoDto>

    @DELETE("api/recintos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}