package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.Destinatario
import com.example.vecinoszaror.model.TipoNotificacion
import com.example.vecinoszaror.remote.AvisoEnviadoDto
import com.example.vecinoszaror.remote.AvisoRequestDto
import com.example.vecinoszaror.remote.CantidadDto
import com.example.vecinoszaror.remote.NotificacionDto
import com.example.vecinoszaror.remote.NotificacionesApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private fun aviso(id: Long, leida: Boolean = false, fecha: Long = id) = NotificacionDto(
    id = id, tipo = TipoNotificacion.PAGO_REGISTRADO, titulo = "Aviso $id", mensaje = "Texto",
    reservaId = 5, leida = leida, fechaCreacion = fecha
)

private fun <T> errorHttp(codigo: Int, cuerpo: String = "") =
    Response.error<T>(codigo, cuerpo.toResponseBody(null))

private fun nuevoRepo(api: NotificacionesApi = mockk()) = api to NotificacionRepository(api)

class NotificacionRepositoryTest : FunSpec({

    test("sincronizar carga la bandeja ordenada por fecha y el contador del servidor") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1, fecha = 100), aviso(2, fecha = 300)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(2))

        repo.sincronizar(usuarioId = 4) shouldBe true

        val lista = repo.observarAvisos().first()
        lista.map { it.id } shouldBe listOf(2L, 1L)
        lista.first().usuarioId shouldBe 4
        lista.first().tipo shouldBe TipoNotificacion.PAGO_REGISTRADO
        repo.observarNoLeidos().first() shouldBe 2
    }

    test("sincronizar devuelve false y conserva lo anterior si falla el servidor o no hay red") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(1))
        repo.sincronizar(4)

        coEvery { api.listar() } returns errorHttp(500)
        repo.sincronizar(4) shouldBe false

        coEvery { api.listar() } throws IOException("sin red")
        repo.sincronizar(4) shouldBe false

        repo.observarAvisos().first().size shouldBe 1
        repo.observarNoLeidos().first() shouldBe 1
    }

    test("marcarLeida actualiza el aviso y baja el contador solo si estaba sin leer") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1), aviso(2, leida = true)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(1))
        coEvery { api.marcarLeida(any()) } returns Response.success(null)
        repo.sincronizar(4)

        repo.marcarLeida(1) shouldBe ResultadoAvisos.Exito(0)
        repo.observarNoLeidos().first() shouldBe 0
        repo.observarAvisos().first().all { it.leida } shouldBe true

        repo.marcarLeida(2)
        repo.observarNoLeidos().first() shouldBe 0
    }

    test("marcarLeida no cambia nada si el servidor responde 404") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(1))
        coEvery { api.marcarLeida(1) } returns errorHttp(
            404, """{"error":"No encontrado","mensaje":"El aviso no existe"}"""
        )
        repo.sincronizar(4)

        repo.marcarLeida(1) shouldBe ResultadoAvisos.Rechazado("El aviso no existe")

        repo.observarAvisos().first().single().leida shouldBe false
        repo.observarNoLeidos().first() shouldBe 1
    }

    test("marcarTodasLeidas deja todo leído y el contador en 0") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1), aviso(2)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(2))
        coEvery { api.marcarTodasLeidas() } returns Response.success(CantidadDto(2))
        repo.sincronizar(4)

        repo.marcarTodasLeidas() shouldBe ResultadoAvisos.Exito(2)

        repo.observarNoLeidos().first() shouldBe 0
        repo.observarAvisos().first().all { it.leida } shouldBe true
    }

    test("enviarAviso devuelve a cuántas personas llegó") {
        val (api, repo) = nuevoRepo()
        coEvery { api.enviarAviso(AvisoRequestDto("Corte de agua", "Mañana 9:00", Destinatario.VECINOS)) } returns
                Response.success(AvisoEnviadoDto(12))

        repo.enviarAviso("Corte de agua", "Mañana 9:00", Destinatario.VECINOS) shouldBe ResultadoAvisos.Exito(12)
    }

    test("enviarAviso entrega el motivo del 422 cuando no queda a quién enviarlo") {
        val (api, repo) = nuevoRepo()
        coEvery { api.enviarAviso(any()) } returns errorHttp(
            422, """{"error":"Regla de negocio","mensaje":"No hay usuarios activos que reciban este aviso"}"""
        )

        repo.enviarAviso("Hola", "Texto", Destinatario.DIRECTIVA) shouldBe
                ResultadoAvisos.Rechazado("No hay usuarios activos que reciban este aviso")
    }

    test("enviarAviso responde SinPermiso con 403 y SinConexion sin red") {
        val (api, repo) = nuevoRepo()
        coEvery { api.enviarAviso(any()) } returns errorHttp(403)
        repo.enviarAviso("Hola", "Texto", Destinatario.TODOS) shouldBe ResultadoAvisos.SinPermiso

        coEvery { api.enviarAviso(any()) } throws IOException("sin red")
        repo.enviarAviso("Hola", "Texto", Destinatario.TODOS) shouldBe ResultadoAvisos.SinConexion
    }

    test("refrescarContador actualiza solo el número") {
        val (api, repo) = nuevoRepo()
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(7))

        repo.refrescarContador() shouldBe true

        repo.observarNoLeidos().first() shouldBe 7
        repo.observarAvisos().first() shouldBe emptyList()
    }

    test("limpiar vacía la bandeja y el contador") {
        val (api, repo) = nuevoRepo()
        coEvery { api.listar() } returns Response.success(listOf(aviso(1)))
        coEvery { api.cantidadNoLeidas() } returns Response.success(CantidadDto(1))
        repo.sincronizar(4)

        repo.limpiar()

        repo.observarAvisos().first() shouldBe emptyList()
        repo.observarNoLeidos().first() shouldBe 0
    }
})
