package com.example.vecinoszaror.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.vecinoszaror.database.dao.UsuarioDao
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.remote.AuthApi
import com.example.vecinoszaror.remote.LoginRequestDto
import com.example.vecinoszaror.remote.SesionToken
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class AuthRepository(
    private val api: AuthApi,
    private val usuarioDao: UsuarioDao
) {

    val sesionExpirada: Flow<Unit> get() = SesionToken.sesionExpirada

    suspend fun iniciarSesion(email: String, clave: String): ResultadoLogin = try {
        val respuesta = api.login(LoginRequestDto(email.trim().lowercase(), clave))
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null -> {
                SesionToken.guardar(cuerpo.token)
                val datos = cuerpo.usuario
                val usuario = Usuario(
                    id = datos.id,
                    nombre = datos.nombre,
                    apellido = datos.apellido,
                    email = datos.email,
                    telefono = datos.telefono,
                    claveHash = "", // la clave vive solo en el backend
                    rolId = datos.rolId,
                    activo = datos.activo ?: true,
                    fechaCreacion = datos.fechaCreacion ?: System.currentTimeMillis()
                )
                asegurarUsuarioLocal(usuario)
                ResultadoLogin.Exito(
                    SesionUsuario(
                        usuario = usuario,
                        rol = Rol(id = datos.rolId, nombre = datos.rolNombre, descripcion = ""),
                        permisos = cuerpo.permisos.toSet()
                    )
                )
            }
            respuesta.code() == 401 -> ResultadoLogin.CredencialesInvalidas
            else -> ResultadoLogin.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoLogin.SinConexion
    } catch (e: Exception) {
        ResultadoLogin.ErrorServidor
    }

    fun cerrarSesion() {
        SesionToken.limpiar()
    }

    private suspend fun asegurarUsuarioLocal(usuario: Usuario) {
        try {
            usuarioDao.insertar(usuario)
        } catch (e: SQLiteConstraintException) {
        }
    }
}
