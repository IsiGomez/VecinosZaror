package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.Usuario
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

data class UsuarioCrearDto(
    val nombre: String,
    val apellido: String,
    val email: String,
    val telefono: String?,
    val clave: String,
    val rolId: Long
)
data class UsuarioEditarDto(
    val nombre: String,
    val apellido: String,
    val email: String,
    val telefono: String?,
    val rolId: Long,
    val activo: Boolean,
    val nuevaClave: String?
)

data class PerfilDto(
    val nombre: String,
    val apellido: String,
    val telefono: String?
)
data class CambiarClaveDto(
    val claveActual: String,
    val claveNueva: String
)

data class PermisoDto(
    val id: Long,
    val codigo: String,
    val descripcion: String,
    val modulo: String
)
data class RolDto(
    val id: Long,
    val nombre: String,
    val descripcion: String? = null,
    val permisos: List<PermisoDto> = emptyList()
)

data class OlvidoClaveDto(val email: String)

data class MensajeDto(val mensaje: String? = null)

fun UsuarioSesionDto.aUsuario(): Usuario = Usuario(
    id = id,
    nombre = nombre,
    apellido = apellido,
    email = email,
    telefono = telefono,
    claveHash = "",
    rolId = rolId,
    activo = activo ?: true,
    fechaCreacion = fechaCreacion ?: System.currentTimeMillis()
)

/** usuarios-service: usuarios, roles, permisos y la solicitud de clave nueva. */
interface UsuariosApi {

    @GET("api/usuarios")
    suspend fun listar(): Response<List<UsuarioSesionDto>>

    @POST("api/usuarios")
    suspend fun crear(@Body usuario: UsuarioCrearDto): Response<UsuarioSesionDto>

    @PUT("api/usuarios/{id}")
    suspend fun editar(@Path("id") id: Long, @Body usuario: UsuarioEditarDto): Response<UsuarioSesionDto>

    @PUT("api/usuarios/{id}/perfil")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body perfil: PerfilDto): Response<UsuarioSesionDto>

    @PUT("api/usuarios/{id}/clave")
    suspend fun cambiarClave(@Path("id") id: Long, @Body clave: CambiarClaveDto): Response<Unit>

    @GET("api/roles")
    suspend fun roles(): Response<List<RolDto>>

    @GET("api/permisos")
    suspend fun permisos(): Response<List<PermisoDto>>

    @PUT("api/roles/{rolId}/permisos/{permisoId}")
    suspend fun asignarPermiso(@Path("rolId") rolId: Long, @Path("permisoId") permisoId: Long): Response<Unit>

    @DELETE("api/roles/{rolId}/permisos/{permisoId}")
    suspend fun quitarPermiso(@Path("rolId") rolId: Long, @Path("permisoId") permisoId: Long): Response<Unit>

    @POST("api/auth/olvido-clave")
    suspend fun olvidoClave(@Body datos: OlvidoClaveDto): Response<MensajeDto>
}
