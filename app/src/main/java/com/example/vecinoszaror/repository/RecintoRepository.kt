package com.example.vecinoszaror.repository

import com.example.vecinoszaror.database.dao.RecintoDao
import com.example.vecinoszaror.model.Recinto
import com.example.vecinoszaror.remote.RecintoDto
import com.example.vecinoszaror.remote.RecintosApi
import com.example.vecinoszaror.remote.aDto
import com.example.vecinoszaror.remote.aRecinto
import kotlinx.coroutines.flow.Flow
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class RecintoRepository(
    private val recintoDao: RecintoDao,
    private val api: RecintosApi
) {

    fun observarActivos(): Flow<List<Recinto>> = recintoDao.observarActivos()

    fun observarTodos(): Flow<List<Recinto>> = recintoDao.observarTodos()

    suspend fun obtenerPorId(id: Long): Recinto? = recintoDao.obtenerPorId(id)

    /** Baja los recintos del microservicio y actualiza la caché. Devuelve false si falla. */
    suspend fun sincronizar(): Boolean = try {
        recintoDao.upsertarTodos(api.listar().map { it.aRecinto() })
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun crear(recinto: Recinto): ResultadoRecinto =
        guardarRemoto { api.crear(recinto.aDto()) }

    suspend fun editar(recinto: Recinto): ResultadoRecinto =
        guardarRemoto { api.actualizar(recinto.id, recinto.aDto()) }

    private suspend fun guardarRemoto(llamada: suspend () -> Response<RecintoDto>): ResultadoRecinto = try {
        val respuesta = llamada()
        when {
            respuesta.isSuccessful -> {
                respuesta.body()?.let { recintoDao.upsertar(it.aRecinto()) }
                ResultadoRecinto.Guardado
            }
            respuesta.code() == 409 -> ResultadoRecinto.NombreDuplicado
            else -> ResultadoRecinto.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoRecinto.SinConexion
    }
}
