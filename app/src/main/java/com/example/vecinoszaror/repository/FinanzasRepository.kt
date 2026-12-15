package com.example.vecinoszaror.repository

import android.net.Uri
import com.example.vecinoszaror.model.EstadoPago
import com.example.vecinoszaror.model.CategoriaGasto
import com.example.vecinoszaror.model.Gasto
import com.example.vecinoszaror.model.InformeFinanciero
import com.example.vecinoszaror.model.MetodoPago
import com.example.vecinoszaror.model.Pago
import com.example.vecinoszaror.model.ResumenPago
import com.example.vecinoszaror.remote.FinanzasApi
import com.example.vecinoszaror.remote.GastoDto
import com.example.vecinoszaror.remote.GastoRequestDto
import com.example.vecinoszaror.remote.InformeDto
import com.example.vecinoszaror.remote.InformeRequestDto
import com.example.vecinoszaror.remote.PagoDto
import com.example.vecinoszaror.remote.PagoRequestDto
import com.example.vecinoszaror.remote.PublicacionRequestDto
import com.example.vecinoszaror.remote.ResumenPagoDto
import com.example.vecinoszaror.remote.mensajeDelServidor
import com.example.vecinoszaror.util.LectorComprobante
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Los comprobantes se suben aparte: primero se crea el pago o gasto y luego se hace el PUT del archivo.
 * Para mostrarlos, `comprobanteUri` trae la URL de descarga (Coil le agrega el token).
 */
class FinanzasRepository(
    private val api: FinanzasApi,
    private val lector: LectorComprobante,
    private val urlBase: String
) {

    private val pagos = MutableStateFlow<List<Pago>>(emptyList())
    private val gastos = MutableStateFlow<List<Gasto>>(emptyList())
    private val informes = MutableStateFlow<List<InformeFinanciero>>(emptyList())

    fun observarPagos(): Flow<List<Pago>> = pagos

    fun observarTotalIngresos(): Flow<Long> =
        pagos.map { lista -> lista.filter { !it.devuelto }.sumOf { it.monto } }.distinctUntilChanged()

    fun observarGastos(): Flow<List<Gasto>> = gastos

    fun observarTotalGastos(): Flow<Long> = gastos.map { lista -> lista.sumOf { it.monto } }.distinctUntilChanged()

    fun observarInformes(): Flow<List<InformeFinanciero>> = informes

    fun observarInformesPublicados(): Flow<List<InformeFinanciero>> =
        informes.map { lista -> lista.filter { it.publicado } }

    fun limpiar() {
        pagos.value = emptyList()
        gastos.value = emptyList()
        informes.value = emptyList()
    }


    suspend fun sincronizarMovimientos(): Boolean = try {
        val listaPagos = pedirLista { api.listarPagos() }
        val listaGastos = pedirLista { api.listarGastos() }
        if (listaPagos == null || listaGastos == null) {
            false
        } else {
            pagos.value = listaPagos.map { it.aPago() }
            gastos.value = listaGastos.map { it.aGasto() }
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }
    suspend fun sincronizarInformes(): Boolean = try {
        val lista = pedirLista { api.listarInformes() }
        if (lista == null) {
            false
        } else {
            informes.value = lista.map { it.aInforme() }.sortedByDescending { it.fechaGeneracion }
            true
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun obtenerResumen(reservaId: Long): ResumenPago? = try {
        val respuesta = api.resumenDeReserva(reservaId)
        if (respuesta.isSuccessful) respuesta.body()?.aResumen() else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    suspend fun obtenerResumenes(reservaIds: List<Long>): Map<Long, ResumenPago> {
        if (reservaIds.isEmpty()) return emptyMap()
        return try {
            val respuesta = api.resumenes(reservaIds)
            if (respuesta.isSuccessful) {
                respuesta.body().orEmpty().map { it.aResumen() }.associateBy { it.reservaId }
            } else {
                emptyMap()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyMap()
        }
    }

    // --- Pagos ---
    suspend fun registrarPago(
        reservaId: Long,
        monto: Long,
        metodo: MetodoPago,
        observacion: String? = null
    ): ResultadoFinanzas = enviar({ api.registrarPago(PagoRequestDto(reservaId, monto, metodo, observacion)) }) { dto ->
        pagos.update { listOf(dto.aPago()) + it }
        dto.id
    }
    suspend fun adjuntarComprobantePago(pagoId: Long, foto: Uri): ResultadoFinanzas {
        val parte = prepararArchivo(foto) ?: return ResultadoFinanzas.Rechazado(MENSAJE_FOTO_ILEGIBLE)
        return enviar({ api.subirComprobantePago(pagoId, parte) }) { dto ->
            pagos.update { lista -> lista.map { if (it.id == dto.id) dto.aPago() else it } }
            dto.id
        }
    }

    // --- Gastos ---
    suspend fun registrarGasto(
        categoria: CategoriaGasto,
        descripcion: String,
        monto: Long
    ): ResultadoFinanzas = enviar({ api.registrarGasto(GastoRequestDto(categoria, descripcion.trim(), monto)) }) { dto ->
        gastos.update { listOf(dto.aGasto()) + it }
        dto.id
    }
    suspend fun adjuntarComprobanteGasto(gastoId: Long, foto: Uri): ResultadoFinanzas {
        val parte = prepararArchivo(foto) ?: return ResultadoFinanzas.Rechazado(MENSAJE_FOTO_ILEGIBLE)
        return enviar({ api.subirComprobanteGasto(gastoId, parte) }) { dto ->
            gastos.update { lista -> lista.map { if (it.id == dto.id) dto.aGasto() else it } }
            dto.id
        }
    }

    // --- Informes / rendición de cuentas ---

    /** Calcula ingresos, gastos y saldo del período y guarda el informe (sin publicar). */
    suspend fun generarInforme(
        titulo: String,
        periodoInicio: Long,
        periodoFin: Long,
        observaciones: String? = null
    ): ResultadoFinanzas = enviar({
        api.generarInforme(InformeRequestDto(titulo.trim(), periodoInicio, periodoFin, observaciones))
    }) { dto ->
        informes.update { listOf(dto.aInforme()) + it }
        dto.id
    }
    suspend fun cambiarPublicacion(informeId: Long, publicado: Boolean): ResultadoFinanzas =
        enviar({ api.cambiarPublicacion(informeId, PublicacionRequestDto(publicado)) }) { dto ->
            informes.update { lista -> lista.map { if (it.id == dto.id) dto.aInforme() else it } }
            dto.id
        }

    // --- Apoyo ---

    private suspend fun prepararArchivo(foto: Uri): MultipartBody.Part? {
        val archivo = lector.leer(foto) ?: return null
        val cuerpo = archivo.bytes.toRequestBody(archivo.mime.toMediaType())
        return MultipartBody.Part.createFormData("archivo", archivo.nombre, cuerpo)
    }

    private suspend fun <T> pedirLista(llamada: suspend () -> Response<List<T>>): List<T>? {
        val respuesta = llamada()
        return when {
            respuesta.isSuccessful -> respuesta.body().orEmpty()
            respuesta.code() == 403 -> emptyList()
            else -> null
        }
    }

    private suspend fun <D> enviar(
        llamada: suspend () -> Response<D>,
        alExito: (D) -> Long
    ): ResultadoFinanzas = try {
        val respuesta = llamada()
        val cuerpo = respuesta.body()
        when {
            respuesta.isSuccessful && cuerpo != null -> ResultadoFinanzas.Guardado(alExito(cuerpo))
            respuesta.code() == 403 -> ResultadoFinanzas.SinPermiso
            respuesta.code() in listOf(400, 404, 409, 413, 415, 422) ->
                ResultadoFinanzas.Rechazado(respuesta.mensajeDelServidor() ?: MENSAJE_RECHAZO_GENERICO)
            else -> ResultadoFinanzas.ErrorServidor
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        ResultadoFinanzas.SinConexion
    }

    private fun urlComprobante(recurso: String, id: Long) = "${urlBase}api/$recurso/$id/comprobante"

    private fun PagoDto.aPago() = Pago(
        id = id,
        reservaId = reservaId,
        monto = monto,
        metodo = metodo ?: MetodoPago.OTRO,
        fechaPago = fechaPago,
        comprobanteUri = if (tieneComprobante == true) urlComprobante("pagos", id) else null,
        observacion = observacion,
        registradoPorId = registradoPorId,
        devuelto = devuelto == true,
        fechaDevolucion = fechaDevolucion
    )

    private fun GastoDto.aGasto() = Gasto(
        id = id,
        categoria = categoria ?: CategoriaGasto.OTRO,
        descripcion = descripcion,
        monto = monto,
        fechaGasto = fechaGasto,
        comprobanteUri = if (tieneComprobante == true) urlComprobante("gastos", id) else null,
        registradoPorId = registradoPorId
    )

    private fun InformeDto.aInforme() = InformeFinanciero(
        id = id,
        titulo = titulo,
        periodoInicio = periodoInicio,
        periodoFin = periodoFin,
        totalIngresos = totalIngresos,
        totalGastos = totalGastos,
        saldo = saldo,
        observaciones = observaciones,
        generadoPorId = generadoPorId,
        fechaGeneracion = fechaGeneracion,
        publicado = publicado == true
    )

    private fun ResumenPagoDto.aResumen() = ResumenPago(
        reservaId = reservaId,
        montoTotal = montoTotal,
        pagado = pagado,
        devuelto = devuelto,
        pendiente = pendiente,
        estadoPago = estadoPago ?: EstadoPago.PENDIENTE
    )

    private companion object {
        const val MENSAJE_FOTO_ILEGIBLE =
            "No se pudo leer la foto del comprobante. Elige otra o quítala."
        const val MENSAJE_RECHAZO_GENERICO = "El servidor no aceptó la solicitud."
    }
}
