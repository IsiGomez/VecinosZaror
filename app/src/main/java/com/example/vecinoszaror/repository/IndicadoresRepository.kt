package com.example.vecinoszaror.repository

import com.example.vecinoszaror.remote.CotizacionDto
import com.example.vecinoszaror.remote.IndicadoresApi
import kotlin.coroutines.cancellation.CancellationException

class IndicadoresRepository(private val api: IndicadoresApi) {

    /** Devuelve las cotizaciones o un Result.failure si falla la red. */
    suspend fun obtener(): Result<List<CotizacionDto>> = try {
        Result.success(api.obtenerCotizaciones())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}