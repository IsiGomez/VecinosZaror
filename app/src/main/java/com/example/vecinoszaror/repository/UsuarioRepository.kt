package com.example.vecinoszaror.repository

import com.example.vecinoszaror.database.dao.UsuarioDao
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.remote.CambiarClaveDto
import com.example.vecinoszaror.remote.OlvidoClaveDto
import com.example.vecinoszaror.remote.PerfilDto
import com.example.vecinoszaror.remote.UsuarioCrearDto
import com.example.vecinoszaror.remote.UsuarioEditarDto
import com.example.vecinoszaror.remote.UsuarioSesionDto
import com.example.vecinoszaror.remote.UsuariosApi
import com.example.vecinoszaror.remote.aUsuario
import com.example.vecinoszaror.remote.mensajeDelServidor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class UsuarioRepository(
    private val api: UsuariosApi,
    private val usuarioDao: UsuarioDao
) {

    private val _usuarios = MutableStateFlow<List<Usuario>>(emptyList())

    fun observarUsuarios(): Flow<List<Usuario>> = _usuarios.asStateFlow()

    suspend fun sincronizar(): Boolean = try {
        val respuesta = api.listar()
        val cuerpo = respuesta.body()
        if (respuesta.isSuccessful && cuerpo != null) {
            _usuarios.value = cuerpo.map { it.aUsuario() }
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun registrar(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String?,
        clave: String,
        rolId: Long
    ): ResultadoUsuario = guardar {
        api.crear(
            UsuarioCrearDto(
                nombre = nombre.trim(),
                apellido = apellido.trim(),
                email = email.trim().lowercase(),
                telefono = telefono?.trim()?.takeIf { it.isNotEmpty() },
                clave = clave,
                rolId = rolId
            )
        )
    }

    /** Guarda los cambios de un usuario. Si [nuevaClave] no es null, también le cambia la clave. */
    suspend fun editar(usuario: Usuario, nuevaClave: String?): ResultadoUsuario = guardar {
        api.editar(
            usuario.id,
            UsuarioEditarDto(
                nombre = usuario.nombre.trim(),
                apellido = usuario.apellido.trim(),
                email = usuario.email.trim().lowercase(),
                telefono = usuario.telefono?.trim()?.takeIf { it.isNotEmpty() },
                rolId = usuario.rolId,
                activo = usuario.activo,
                nuevaClave = nuevaClave
            )
        )
    }

    /**
     * Guarda los datos personales de un usuario (no toca correo, clave, rol ni estado).
     * Devuelve el usuario ya actualizado, o null si no existe.
     */
    suspend fun actualizarPerfil(usuarioId: Long, nombre: String, apellido: String, telefono: String?): Usuario? = try {
        val respuesta = api.actualizarPerfil(
            usuarioId,
            PerfilDto(
                nombre = nombre.trim(),
                apellido = apellido.trim(),
                telefono = telefono?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
        val cuerpo = respuesta.body()
        if (respuesta.isSuccessful && cuerpo != null) {
            cuerpo.aUsuario().also { reflejarCambio(it) }
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    suspend fun cambiarClave(usuarioId: Long, claveActual: String, claveNueva: String): ResultadoCambioClave = try {
        val respuesta = api.cambiarClave(usuarioId, CambiarClaveDto(claveActual, claveNueva))
        when {
            respuesta.isSuccessful -> ResultadoCambioClave.Cambiada
            respuesta.code() == 400 && respuesta.mensajeDelServidor()?.contains(MENSAJE_CLAVE_ACTUAL, ignoreCase = true) == true ->
                ResultadoCambioClave.ClaveActualIncorrecta
            else -> ResultadoCambioClave.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoCambioClave.SinConexion
    } catch (e: Exception) {
        ResultadoCambioClave.ErrorServidor
    }

    suspend fun solicitarNuevaClave(email: String): ResultadoSolicitudClave = try {
        val respuesta = api.olvidoClave(OlvidoClaveDto(email.trim()))
        if (respuesta.isSuccessful) ResultadoSolicitudClave.Enviada else ResultadoSolicitudClave.ErrorServidor
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoSolicitudClave.SinConexion
    } catch (e: Exception) {
        ResultadoSolicitudClave.ErrorServidor
    }

    // TEMPORAL

    /** Lo usa el detalle de la reserva. */
    suspend fun obtenerPorId(id: Long): Usuario? = usuarioDao.obtenerPorId(id)

    /** Lo usa el envío de avisos. */
    suspend fun obtenerActivosPorRoles(nombresRol: List<String>): List<Usuario> =
        usuarioDao.obtenerActivosPorRoles(nombresRol)

    // Auxiliares

    private suspend fun guardar(llamada: suspend () -> Response<UsuarioSesionDto>): ResultadoUsuario = try {
        val respuesta = llamada()
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null -> {
                val usuario = cuerpo.aUsuario()
                reflejarCambio(usuario)
                ResultadoUsuario.Guardado(usuario)
            }
            respuesta.code() == 409 -> ResultadoUsuario.EmailDuplicado
            respuesta.code() == 403 -> ResultadoUsuario.SinPermiso
            respuesta.code() == 400 -> respuesta.mensajeDelServidor()
                ?.let { ResultadoUsuario.Rechazado(it) } ?: ResultadoUsuario.ErrorServidor
            else -> ResultadoUsuario.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoUsuario.SinConexion
    } catch (e: Exception) {
        ResultadoUsuario.ErrorServidor
    }

    private suspend fun reflejarCambio(usuario: Usuario) {
        _usuarios.update { lista ->
            if (lista.any { it.id == usuario.id }) {
                lista.map { if (it.id == usuario.id) usuario else it }
            } else {
                lista + usuario
            }
        }
        usuarioDao.reflejar(usuario)
    }

    private companion object {
        const val MENSAJE_CLAVE_ACTUAL = "clave actual"
    }
}
