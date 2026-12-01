package com.example.vecinoszaror.remote

import retrofit2.http.GET

/** Una cotización de cl.dolarapi.com: valores en pesos chilenos por unidad de la moneda. */
data class CotizacionDto(
    val moneda: String? = null,
    val nombre: String? = null,
    val compra: Double? = null,
    val venta: Double? = null,
    val ultimoCierre: Double? = null,
    val fechaActualizacion: String? = null
)

interface IndicadoresApi {
    @GET("v1/cotizaciones")
    suspend fun obtenerCotizaciones(): List<CotizacionDto>
}