package com.example.vecinoszaror.repository

import android.net.Uri
import com.example.vecinoszaror.model.CategoriaGasto
import com.example.vecinoszaror.model.EstadoPago
import com.example.vecinoszaror.model.MetodoPago
import com.example.vecinoszaror.remote.FinanzasApi
import com.example.vecinoszaror.remote.GastoDto
import com.example.vecinoszaror.remote.InformeDto
import com.example.vecinoszaror.remote.PagoDto
import com.example.vecinoszaror.remote.ResumenPagoDto
import com.example.vecinoszaror.util.ArchivoComprobante
import com.example.vecinoszaror.util.LectorComprobante
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private const val URL = "http://servidor/"

private class EntornoFinanzas {
    val api = mockk<FinanzasApi>()
    val lector = mockk<LectorComprobante>()
    val repo = FinanzasRepository(api, lector, URL)
}

private fun pagoDto(id: Long = 1, monto: Long = 10_000, devuelto: Boolean = false, comprobante: Boolean = false) =
    PagoDto(
        id = id, reservaId = 7, monto = monto, metodo = MetodoPago.TRANSFERENCIA, fechaPago = 1_000,
        registradoPorId = 3, devuelto = devuelto, tieneComprobante = comprobante
    )

private fun gastoDto(id: Long = 1, monto: Long = 5_000) =
    GastoDto(id = id, categoria = CategoriaGasto.LUZ, descripcion = "Cuenta de luz", monto = monto,
        fechaGasto = 2_000, registradoPorId = 3)

private fun informeDto(publicado: Boolean = false) =
    InformeDto(id = 9, titulo = "Octubre", periodoInicio = 1, periodoFin = 2, totalIngresos = 30_000,
        totalGastos = 10_000, saldo = 20_000, generadoPorId = 3, fechaGeneracion = 3_000, publicado = publicado)

private fun <T> errorHttp(codigo: Int, cuerpo: String = "") =
    Response.error<T>(codigo, cuerpo.toResponseBody(null))

class FinanzasRepositoryTest : FunSpec({

    test("sincronizarMovimientos carga pagos y gastos y los totales no cuentan los pagos devueltos") {
        val e = EntornoFinanzas()
        coEvery { e.api.listarPagos() } returns Response.success(
            listOf(pagoDto(1, 10_000), pagoDto(2, 4_000, devuelto = true))
        )
        coEvery { e.api.listarGastos() } returns Response.success(listOf(gastoDto(1, 5_000), gastoDto(2, 1_000)))

        e.repo.sincronizarMovimientos() shouldBe true

        e.repo.observarPagos().first().size shouldBe 2
        e.repo.observarTotalIngresos().first() shouldBe 10_000
        e.repo.observarTotalGastos().first() shouldBe 6_000
    }

    test("sincronizarMovimientos trata el 403 como sin datos, no como error") {
        val e = EntornoFinanzas()
        coEvery { e.api.listarPagos() } returns errorHttp(403)
        coEvery { e.api.listarGastos() } returns errorHttp(403)

        e.repo.sincronizarMovimientos() shouldBe true

        e.repo.observarPagos().first() shouldBe emptyList()
    }

    test("sincronizarMovimientos devuelve false y no borra lo que había si falla el servidor") {
        val e = EntornoFinanzas()
        coEvery { e.api.listarPagos() } returns Response.success(listOf(pagoDto(1)))
        coEvery { e.api.listarGastos() } returns Response.success(listOf(gastoDto()))
        e.repo.sincronizarMovimientos()

        coEvery { e.api.listarPagos() } returns errorHttp(500)

        e.repo.sincronizarMovimientos() shouldBe false
        e.repo.observarPagos().first().size shouldBe 1
    }

    test("sincronizarMovimientos devuelve false si no hay conexión") {
        val e = EntornoFinanzas()
        coEvery { e.api.listarPagos() } throws IOException("sin red")

        e.repo.sincronizarMovimientos() shouldBe false
    }

    test("un pago con comprobante trae la URL de descarga en comprobanteUri") {
        val e = EntornoFinanzas()
        coEvery { e.api.listarPagos() } returns Response.success(
            listOf(pagoDto(5, comprobante = true), pagoDto(6, comprobante = false))
        )
        coEvery { e.api.listarGastos() } returns Response.success(emptyList())

        e.repo.sincronizarMovimientos()

        val pagos = e.repo.observarPagos().first().associateBy { it.id }
        pagos.getValue(5).comprobanteUri shouldBe "http://servidor/api/pagos/5/comprobante"
        pagos.getValue(6).comprobanteUri shouldBe null
    }

    test("registrarPago guarda el pago devuelto por el servidor al inicio de la lista") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarPago(any()) } returns Response.success(pagoDto(id = 11))

        val resultado = e.repo.registrarPago(7, 10_000, MetodoPago.TRANSFERENCIA, null)

        resultado shouldBe ResultadoFinanzas.Guardado(11)
        e.repo.observarPagos().first().map { it.id } shouldBe listOf(11L)
    }

    test("registrarPago entrega el motivo del 422 del servidor") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarPago(any()) } returns errorHttp(
            422, """{"error":"Regla de negocio","mensaje":"El monto supera lo que falta por pagar"}"""
        )

        e.repo.registrarPago(7, 99_999, MetodoPago.EFECTIVO, null) shouldBe
                ResultadoFinanzas.Rechazado("El monto supera lo que falta por pagar")
        e.repo.observarPagos().first() shouldBe emptyList()
    }

    test("registrarPago responde SinPermiso con 403 y SinConexion sin red") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarPago(any()) } returns errorHttp(403)
        e.repo.registrarPago(7, 1, MetodoPago.EFECTIVO, null) shouldBe ResultadoFinanzas.SinPermiso

        coEvery { e.api.registrarPago(any()) } throws IOException("sin red")
        e.repo.registrarPago(7, 1, MetodoPago.EFECTIVO, null) shouldBe ResultadoFinanzas.SinConexion
    }

    test("adjuntarComprobantePago sube el archivo y actualiza el pago en la lista") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarPago(any()) } returns Response.success(pagoDto(id = 11))
        e.repo.registrarPago(7, 10_000, MetodoPago.EFECTIVO, null)

        val foto = mockk<Uri>()
        coEvery { e.lector.leer(foto) } returns ArchivoComprobante("comprobante.jpg", "image/jpeg", byteArrayOf(1, 2, 3))
        coEvery { e.api.subirComprobantePago(11, any()) } returns Response.success(pagoDto(id = 11, comprobante = true))

        e.repo.adjuntarComprobantePago(11, foto) shouldBe ResultadoFinanzas.Guardado(11)

        e.repo.observarPagos().first().single().comprobanteUri shouldBe "http://servidor/api/pagos/11/comprobante"
    }

    test("adjuntarComprobanteGasto responde Rechazado si el servidor no acepta el archivo") {
        val e = EntornoFinanzas()
        val foto = mockk<Uri>()
        coEvery { e.lector.leer(foto) } returns ArchivoComprobante("comprobante.png", "image/png", byteArrayOf(1))
        coEvery { e.api.subirComprobanteGasto(4, any()) } returns errorHttp(
            415, """{"error":"Archivo no válido","mensaje":"Solo se aceptan JPG, PNG, WEBP o PDF"}"""
        )

        e.repo.adjuntarComprobanteGasto(4, foto) shouldBe
                ResultadoFinanzas.Rechazado("Solo se aceptan JPG, PNG, WEBP o PDF")
    }

    test("registrarGasto agrega el gasto y suma al total") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarGasto(any()) } returns Response.success(gastoDto(id = 2, monto = 8_000))

        e.repo.registrarGasto(CategoriaGasto.LUZ, " Cuenta de luz ", 8_000) shouldBe ResultadoFinanzas.Guardado(2)

        e.repo.observarTotalGastos().first() shouldBe 8_000
    }

    test("generarInforme y cambiarPublicacion actualizan la lista; los publicados se filtran aparte") {
        val e = EntornoFinanzas()
        coEvery { e.api.generarInforme(any()) } returns Response.success(informeDto(publicado = false))
        coEvery { e.api.cambiarPublicacion(9, any()) } returns Response.success(informeDto(publicado = true))

        e.repo.generarInforme("Octubre", 1, 2, null) shouldBe ResultadoFinanzas.Guardado(9)
        e.repo.observarInformesPublicados().first() shouldBe emptyList()

        e.repo.cambiarPublicacion(9, true) shouldBe ResultadoFinanzas.Guardado(9)
        e.repo.observarInformesPublicados().first().single().publicado shouldBe true
    }

    test("obtenerResumen devuelve el estado de pago del servidor y null si falla") {
        val e = EntornoFinanzas()
        coEvery { e.api.resumenDeReserva(7) } returns Response.success(
            ResumenPagoDto(7, 30_000, 10_000, 0, 20_000, EstadoPago.ABONADO)
        )
        e.repo.obtenerResumen(7)?.estadoPago shouldBe EstadoPago.ABONADO
        e.repo.obtenerResumen(7)?.pendiente shouldBe 20_000

        coEvery { e.api.resumenDeReserva(8) } returns errorHttp(404)
        e.repo.obtenerResumen(8) shouldBe null

        coEvery { e.api.resumenDeReserva(9) } throws IOException("sin red")
        e.repo.obtenerResumen(9) shouldBe null
    }

    test("limpiar vacía pagos, gastos e informes") {
        val e = EntornoFinanzas()
        coEvery { e.api.registrarPago(any()) } returns Response.success(pagoDto())
        e.repo.registrarPago(7, 1, MetodoPago.EFECTIVO, null)

        e.repo.limpiar()

        e.repo.observarPagos().first() shouldBe emptyList()
    }
})
