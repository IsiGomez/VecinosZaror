package com.example.vecinoszaror.repository

import com.example.vecinoszaror.database.dao.RecintoDao
import com.example.vecinoszaror.model.Recinto
import com.example.vecinoszaror.remote.RecintoDto
import com.example.vecinoszaror.remote.RecintosApi
import com.example.vecinoszaror.remote.aRecinto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private class EntornoRecintos {
    val dao = mockk<RecintoDao>(relaxed = true)
    val api = mockk<RecintosApi>()
    val repo = RecintoRepository(dao, api)
}

private val dto = RecintoDto(
    id = 4, nombre = "Cancha", descripcion = null, capacidadPersonas = 30, tarifaBase = 20_000
)
private val recintoNuevo = Recinto(
    nombre = "Cancha", descripcion = "Cancha techada", capacidadPersonas = 30, tarifaBase = 20_000
)

private fun errorHttp(codigo: Int) = Response.error<RecintoDto>(codigo, "".toResponseBody(null))

class RecintoRepositoryTest : FunSpec({

    test("sincronizar guarda en Room lo que devuelve el servidor") {
        val e = EntornoRecintos()
        coEvery { e.api.listar() } returns listOf(dto)

        e.repo.sincronizar() shouldBe true

        coVerify {
            e.dao.upsertarTodos(
                listOf(Recinto(4, "Cancha", "", 30, 20_000, true))
            )
        }
    }

    test("sincronizar devuelve false y no toca Room si no hay conexión") {
        val e = EntornoRecintos()
        coEvery { e.api.listar() } throws IOException("sin red")

        e.repo.sincronizar() shouldBe false

        coVerify(exactly = 0) { e.dao.upsertarTodos(any()) }
    }

    test("crear guarda el recinto devuelto por el servidor y responde Guardado") {
        val e = EntornoRecintos()
        coEvery { e.api.crear(any()) } returns Response.success(dto)

        e.repo.crear(recintoNuevo) shouldBe ResultadoRecinto.Guardado

        coVerify { e.dao.upsertar(dto.aRecinto()) }
    }

    test("crear con nombre repetido responde NombreDuplicado y no toca Room") {
        val e = EntornoRecintos()
        coEvery { e.api.crear(any()) } returns errorHttp(409)

        e.repo.crear(recintoNuevo) shouldBe ResultadoRecinto.NombreDuplicado

        coVerify(exactly = 0) { e.dao.upsertar(any()) }
    }

    test("un error 500 del servidor responde ErrorServidor") {
        val e = EntornoRecintos()
        coEvery { e.api.crear(any()) } returns errorHttp(500)

        e.repo.crear(recintoNuevo) shouldBe ResultadoRecinto.ErrorServidor
    }

    test("sin conexión responde SinConexion") {
        val e = EntornoRecintos()
        coEvery { e.api.crear(any()) } throws IOException("sin red")

        e.repo.crear(recintoNuevo) shouldBe ResultadoRecinto.SinConexion
    }

    test("editar envía el id del recinto al servidor") {
        val e = EntornoRecintos()
        coEvery { e.api.actualizar(5, any()) } returns Response.success(dto.copy(id = 5))

        e.repo.editar(recintoNuevo.copy(id = 5)) shouldBe ResultadoRecinto.Guardado

        coVerify { e.api.actualizar(5, any()) }
    }
})