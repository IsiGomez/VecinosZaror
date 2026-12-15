package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.Destinatario
import com.example.vecinoszaror.model.Notificacion
import com.example.vecinoszaror.model.TipoNotificacion
import com.example.vecinoszaror.remote.AvisoRequestDto
import com.example.vecinoszaror.remote.NotificacionDto
import com.example.vecinoszaror.remote.NotificacionesApi
import com.example.vecinoszaror.remote.mensajeDelServidor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class NotificacionRepository(private val api: NotificacionesApi) {

    private val avisos = MutableStateFlow<List<Notificacion>>(emptyList())
    private val noLeidos = MutableStateFlow(0)

    fun observarAvisos(): Flow<List<Notificacion>> = avisos

    fun observarNoLeidos(): Flow<Int> = noLeidos

    fun limpiar() {
        avisos.value = emptyList()
        noLeidos.value = 0
    }

    /** Baja la bandeja y el contador. */
    suspend fun sincronizar(usuarioId: Long): Boolean = try {
        val lista = api.listar()
        val cantidad = api.cantidadNoLeidas()
        if (!lista.isSuccessful || !cantidad.isSuccessful) {
            false
        } else {
            avisos.value = lista.body().orEmpty()
                .map { it.aAviso(usuarioId) }
                .sortedByDescending { it.fechaCreacion }
            noLeidos.value = (cantidad.body()?.total ?: 0L).toInt()
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    /** Solo vuelve a pedir el contador. */
    suspend fun refrescarContador(): Boolean = try {
        val respuesta = api.cantidadNoLeidas()
        if (respuesta.isSuccessful) {
            noLeidos.value = (respuesta.body()?.total ?: 0L).toInt()
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun marcarLeida(id: Long): ResultadoAvisos {
        val eraNoLeido = avisos.value.any { it.id == id && !it.leida }
        return llamar({ api.marcarLeida(id) }, requiereCuerpo = false) {
            avisos.update { lista -> lista.map { if (it.id == id) it.copy(leida = true) else it } }
            if (eraNoLeido) noLeidos.update { (it - 1).coerceAtLeast(0) }
            0
        }
    }

    suspend fun marcarTodasLeidas(): ResultadoAvisos =
        llamar({ api.marcarTodasLeidas() }) { cuerpo ->
            avisos.update { lista -> lista.map { it.copy(leida = true) } }
            noLeidos.value = 0
            (cuerpo?.total ?: 0L).toInt()
        }

    suspend fun enviarAviso(titulo: String, mensaje: String, destinatario: Destinatario): ResultadoAvisos =
        llamar({ api.enviarAviso(AvisoRequestDto(titulo, mensaje, destinatario)) }) { cuerpo ->
            cuerpo?.enviados ?: 0
        }

    // --- Apoyo ---

    private suspend fun <D> llamar(
        llamada: suspend () -> Response<D>,
        requiereCuerpo: Boolean = true,
        alExito: (D?) -> Int
    ): ResultadoAvisos = try {
        val respuesta = llamada()
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && (cuerpo != null || !requiereCuerpo) -> ResultadoAvisos.Exito(alExito(cuerpo))
            respuesta.code() == 403 -> ResultadoAvisos.SinPermiso
            respuesta.code() in listOf(400, 404, 409, 422) ->
                ResultadoAvisos.Rechazado(respuesta.mensajeDelServidor() ?: MENSAJE_RECHAZO_GENERICO)
            else -> ResultadoAvisos.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoAvisos.SinConexion
    }

    private fun NotificacionDto.aAviso(usuarioId: Long) = Notificacion(
        id = id,
        usuarioId = usuarioId,
        tipo = tipo ?: TipoNotificacion.GENERAL,
        titulo = titulo,
        mensaje = mensaje,
        reservaId = reservaId,
        leida = leida == true,
        fechaCreacion = fechaCreacion
    )

    private companion object {
        const val MENSAJE_RECHAZO_GENERICO = "El servidor no aceptó la solicitud."
    }
}
