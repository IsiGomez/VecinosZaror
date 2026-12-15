package com.example.vecinoszaror.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.vecinoszaror.database.AppDatabase
import com.example.vecinoszaror.model.ReservaConDetalle
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.remote.ObservacionReservaDto
import com.example.vecinoszaror.remote.ReservaDto
import com.example.vecinoszaror.remote.ReservasApi
import com.example.vecinoszaror.remote.SolicitudReservaDto
import com.example.vecinoszaror.remote.aDetalle
import com.example.vecinoszaror.remote.aRecinto
import com.example.vecinoszaror.remote.aReserva
import com.example.vecinoszaror.remote.mensajeDelServidor
import kotlinx.coroutines.flow.Flow
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class ReservaRepository(
    private val db: AppDatabase,
    private val api: ReservasApi
) {

    private val reservaDao = db.reservaDao()
    private val recintoDao = db.recintoDao()
    private val usuarioDao = db.usuarioDao()
    private val rolDao = db.rolDao()

    fun observarTodas(): Flow<List<ReservaConDetalle>> = reservaDao.observarTodas()

    fun observarDetalle(id: Long): Flow<ReservaConDetalle?> = reservaDao.observarDetalle(id)

    fun observarPorUsuario(usuarioId: Long): Flow<List<ReservaConDetalle>> =
        reservaDao.observarPorUsuario(usuarioId)

    // --- Sincronización (GET) ---

    suspend fun sincronizarTodas(): Boolean = sincronizarLista { api.todas() }

    suspend fun sincronizarMias(): Boolean = sincronizarLista { api.misReservas() }

    suspend fun sincronizarDetalle(id: Long): Boolean = try {
        val respuesta = api.detalle(id)
        val cuerpo = respuesta.body()
        if (respuesta.isSuccessful && cuerpo != null) guardar(cuerpo) else false
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun consultarOcupacion(recintoId: Long, desde: Long, hasta: Long): ResultadoOcupacion = try {
        val respuesta = api.disponibilidad(recintoId, desde, hasta)
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null ->
                ResultadoOcupacion.Datos(cuerpo.map { it.aDetalle() }.sortedBy { it.reserva.fechaHoraInicio })
            respuesta.code() == 403 -> ResultadoOcupacion.SinPermiso
            else -> ResultadoOcupacion.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoOcupacion.SinConexion
    } catch (e: Exception) {
        ResultadoOcupacion.ErrorServidor
    }

    // --- Acciones ---

    /**
     * Crea una solicitud PENDIENTE a nombre del usuario de la sesión.
     * El servidor valida recinto activo, capacidad y horario libre.
     */
    suspend fun solicitar(
        recintoId: Long,
        inicio: Long,
        fin: Long,
        motivo: String,
        numeroAsistentes: Int
    ): ResultadoSolicitud {
        if (fin <= inicio || numeroAsistentes <= 0) return ResultadoSolicitud.DatosInvalidos
        return try {
            val respuesta = api.solicitar(
                SolicitudReservaDto(
                    recintoId = recintoId,
                    fechaHoraInicio = inicio,
                    fechaHoraFin = fin,
                    motivo = motivo.trim(),
                    numeroAsistentes = numeroAsistentes
                )
            )
            val cuerpo = respuesta.body()
            when {
                respuesta.isSuccessful && cuerpo != null -> {
                    guardar(cuerpo)
                    ResultadoSolicitud.Creada(cuerpo.id)
                }
                respuesta.code() == 400 -> ResultadoSolicitud.DatosInvalidos
                respuesta.code() == 403 -> ResultadoSolicitud.SinPermiso
                respuesta.code() == 409 -> ResultadoSolicitud.HorarioOcupado
                respuesta.code() == 422 -> {
                    val capacidad = respuesta.mensajeDelServidor()?.let { CAPACIDAD.find(it) }
                        ?.groupValues?.get(1)?.toIntOrNull()
                    if (capacidad != null) ResultadoSolicitud.CapacidadExcedida(capacidad)
                    else ResultadoSolicitud.RecintoNoDisponible
                }
                else -> ResultadoSolicitud.ErrorServidor
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ResultadoSolicitud.SinConexion
        } catch (e: Exception) {
            ResultadoSolicitud.ErrorServidor
        }
    }

    /**
     * Confirma o rechaza una reserva PENDIENTE (Secretaría/Directiva) y avisa al vecino.
     * Quién la gestionó lo registra el servidor con el token.
     */
    suspend fun responder(reservaId: Long, aceptar: Boolean, observacion: String? = null): ResultadoAccionReserva =
        accion(observacion) { cuerpo ->
            if (aceptar) api.confirmar(reservaId, cuerpo) else api.rechazar(reservaId, cuerpo)
        }

    suspend fun cancelar(reservaId: Long, observacion: String? = null): ResultadoAccionReserva =
        accion(observacion) { cuerpo -> api.cancelar(reservaId, cuerpo) }

    // --- Auxiliares ---

    private suspend fun sincronizarLista(llamada: suspend () -> Response<List<ReservaDto>>): Boolean = try {
        val respuesta = llamada()
        val cuerpo = respuesta.body()
        if (respuesta.isSuccessful && cuerpo != null) {
            cuerpo.forEach { guardar(it) }
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    private suspend fun accion(
        observacion: String?,
        llamada: suspend (ObservacionReservaDto) -> Response<ReservaDto>
    ): ResultadoAccionReserva = try {
        val respuesta = llamada(ObservacionReservaDto(observacion?.trim()?.takeIf { it.isNotEmpty() }))
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null -> {
                guardar(cuerpo)
                ResultadoAccionReserva.Exito
            }
            respuesta.code() == 409 -> ResultadoAccionReserva.Conflicto(respuesta.mensajeDelServidor())
            respuesta.code() == 403 -> ResultadoAccionReserva.SinPermiso
            respuesta.code() == 404 -> ResultadoAccionReserva.NoEncontrada
            else -> ResultadoAccionReserva.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoAccionReserva.SinConexion
    } catch (e: Exception) {
        ResultadoAccionReserva.ErrorServidor
    }

    /** Guarda en Room la reserva con su recinto y su solicitante */
    private suspend fun guardar(dto: ReservaDto): Boolean = try {
        db.withTransaction {
            dto.recinto?.let { recintoDao.upsertar(it.aRecinto()) }
            asegurarUsuario(dto)
            val gestionadaPor = dto.gestionadaPorId?.takeIf { usuarioDao.obtenerPorId(it) != null }
            reservaDao.upsertar(dto.aReserva().copy(gestionadaPorId = gestionadaPor))
        }
        true
    } catch (e: SQLiteConstraintException) {
        false
    }

    /**
     * Si el solicitante no existe en Room se crea con lo poco que manda el servidor.
     * Cuando se sincronicen los usuarios o inicie sesión, [reflejar] lo completa.
     */
    private suspend fun asegurarUsuario(dto: ReservaDto) {
        if (usuarioDao.obtenerPorId(dto.usuarioId) != null) return
        val solicitante = dto.solicitante ?: return
        val rol = solicitante.rolNombre?.let { rolDao.obtenerPorNombre(it) } ?: return
        usuarioDao.insertar(
            Usuario(
                id = dto.usuarioId,
                nombre = solicitante.nombre,
                apellido = solicitante.apellido,
                email = "usuario-${dto.usuarioId}@sin-correo.local",
                claveHash = "",
                rolId = rol.id
            )
        )
    }

    private companion object {
        val CAPACIDAD = Regex("""máximo\s+(\d+)""")
    }
}
