package com.example.vecinoszaror.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequestDto(
    val email: String,
    val clave: String
)

data class UsuarioSesionDto(
    val id: Long,
    val nombre: String,
    val apellido: String,
    val email: String,
    val telefono: String? = null,
    val rolId: Long,
    val rolNombre: String,
    val activo: Boolean? = true,
    val fechaCreacion: Long? = null
)

data class LoginResponseDto(
    val token: String,
    val usuario: UsuarioSesionDto,
    val permisos: List<String> = emptyList()
)

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequestDto): Response<LoginResponseDto>
}
