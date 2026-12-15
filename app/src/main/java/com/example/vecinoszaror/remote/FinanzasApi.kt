package com.example.vecinoszaror.remote

import com.example.vecinoszaror.model.CategoriaGasto
import com.example.vecinoszaror.model.EstadoPago
import com.example.vecinoszaror.model.MetodoPago
import okhttp3.MultipartBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query


data class PagoRequestDto(
    val reservaId: Long,
    val monto: Long,
    val metodo: MetodoPago,
    val observacion: String?
)
data class GastoRequestDto(
    val categoria: CategoriaGasto,
    val descripcion: String,
    val monto: Long
)
data class InformeRequestDto(
    val titulo: String,
    val periodoInicio: Long,
    val periodoFin: Long,
    val observaciones: String?
)

data class PublicacionRequestDto(val publicado: Boolean)


data class PagoDto(
    val id: Long,
    val reservaId: Long,
    val monto: Long,
    val metodo: MetodoPago? = null,
    val fechaPago: Long,
    val observacion: String? = null,
    val registradoPorId: Long,
    val devuelto: Boolean? = false,
    val fechaDevolucion: Long? = null,
    val tieneComprobante: Boolean? = false
)
data class GastoDto(
    val id: Long,
    val categoria: CategoriaGasto? = null,
    val descripcion: String,
    val monto: Long,
    val fechaGasto: Long,
    val registradoPorId: Long,
    val tieneComprobante: Boolean? = false
)
data class InformeDto(
    val id: Long,
    val titulo: String,
    val periodoInicio: Long,
    val periodoFin: Long,
    val totalIngresos: Long,
    val totalGastos: Long,
    val saldo: Long,
    val observaciones: String? = null,
    val generadoPorId: Long,
    val fechaGeneracion: Long,
    val publicado: Boolean? = false
)
data class ResumenPagoDto(
    val reservaId: Long,
    val montoTotal: Long,
    val pagado: Long,
    val devuelto: Long,
    val pendiente: Long,
    val estadoPago: EstadoPago? = null
)

interface FinanzasApi {

    // --- Pagos ---
    @POST("api/pagos")
    suspend fun registrarPago(@Body pago: PagoRequestDto): Response<PagoDto>

    @GET("api/pagos")
    suspend fun listarPagos(): Response<List<PagoDto>>

    @GET("api/pagos/reserva/{reservaId}")
    suspend fun pagosDeReserva(@Path("reservaId") reservaId: Long): Response<List<PagoDto>>

    @GET("api/pagos/reserva/{reservaId}/resumen")
    suspend fun resumenDeReserva(@Path("reservaId") reservaId: Long): Response<ResumenPagoDto>

    /** Repite `reservaIds` por cada reserva: ?reservaIds=1&reservaIds=2 */
    @GET("api/pagos/resumenes")
    suspend fun resumenes(@Query("reservaIds") reservaIds: List<Long>): Response<List<ResumenPagoDto>>

    @Multipart
    @PUT("api/pagos/{id}/comprobante")
    suspend fun subirComprobantePago(
        @Path("id") id: Long,
        @Part archivo: MultipartBody.Part
    ): Response<PagoDto>

    // --- Gastos ---
    @POST("api/gastos")
    suspend fun registrarGasto(@Body gasto: GastoRequestDto): Response<GastoDto>

    @GET("api/gastos")
    suspend fun listarGastos(): Response<List<GastoDto>>

    @Multipart
    @PUT("api/gastos/{id}/comprobante")
    suspend fun subirComprobanteGasto(
        @Path("id") id: Long,
        @Part archivo: MultipartBody.Part
    ): Response<GastoDto>

    // --- Informes ---
    @POST("api/informes")
    suspend fun generarInforme(@Body informe: InformeRequestDto): Response<InformeDto>

    @GET("api/informes")
    suspend fun listarInformes(): Response<List<InformeDto>>

    @PUT("api/informes/{id}/publicacion")
    suspend fun cambiarPublicacion(
        @Path("id") id: Long,
        @Body cuerpo: PublicacionRequestDto
    ): Response<InformeDto>
}
