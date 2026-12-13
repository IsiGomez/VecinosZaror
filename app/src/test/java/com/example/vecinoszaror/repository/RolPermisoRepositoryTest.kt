package com.example.vecinoszaror.repository

import com.example.vecinoszaror.remote.PermisoDto
import com.example.vecinoszaror.remote.RolDto
import com.example.vecinoszaror.remote.UsuariosApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private val permisoReservas = PermisoDto(1, "RESERVA_SOLICITAR",
    "Solicitar el arriendo de un recinto", "RESERVAS")
private val permisoPagos = PermisoDto(2, "PAGO_REGISTRAR",
    "Registrar pagos de arriendo", "FINANZAS")

private val rolVecino = RolDto(1, "VECINO", "Vecino", listOf(permisoReservas))
private val rolTesoreria = RolDto(3, "TESORERIA", "Tesorería", emptyList())

private class EntornoRoles {
    val api = mockk<UsuariosApi>()
    val repo = RolPermisoRepository(api)

    suspend fun cargar() {
        coEvery { api.roles() } returns Response.success(listOf(rolVecino, rolTesoreria))
        coEvery { api.permisos() } returns Response.success(listOf(permisoReservas, permisoPagos))
        repo.sincronizar()
    }

    suspend fun codigosDe(rolId: Long): List<String> =
        repo.observarRolesConPermisos().first().first { it.rol.id == rolId }.permisos.map { it.codigo }
}

class RolPermisoRepositoryTest : FunSpec({

    test("sincronizar carga los roles con sus permisos y la lista completa de permisos") {
        val e = EntornoRoles()

        e.cargar()

        e.repo.observarRoles().first().map { it.nombre } shouldBe listOf("VECINO", "TESORERIA")
        e.codigosDe(1) shouldBe listOf("RESERVA_SOLICITAR")
        e.codigosDe(3) shouldBe emptyList()
        e.repo.observarPermisos().first().map { it.codigo } shouldBe listOf("RESERVA_SOLICITAR", "PAGO_REGISTRAR")
    }

    test("sincronizar devuelve false si el servidor rechaza o no hay conexión, y no cambia nada") {
        val e = EntornoRoles()
        coEvery { e.api.roles() } returns Response.error(403, "".toResponseBody(null))
        coEvery { e.api.permisos() } returns Response.success(listOf(permisoReservas))
        e.repo.sincronizar() shouldBe false
        e.repo.observarRoles().first() shouldBe emptyList()

        coEvery { e.api.roles() } throws IOException("sin red")
        e.repo.sincronizar() shouldBe false
    }

    test("asignarPermiso lo agrega al rol una sola vez") {
        val e = EntornoRoles()
        e.cargar()
        coEvery { e.api.asignarPermiso(3, 2) } returns Response.success(Unit)

        e.repo.asignarPermiso(3, 2) shouldBe true
        e.repo.asignarPermiso(3, 2) shouldBe true

        e.codigosDe(3) shouldBe listOf("PAGO_REGISTRAR")
    }

    test("quitarPermiso lo saca del rol") {
        val e = EntornoRoles()
        e.cargar()
        coEvery { e.api.quitarPermiso(1, 1) } returns Response.success(Unit)

        e.repo.quitarPermiso(1, 1) shouldBe true

        e.codigosDe(1) shouldBe emptyList()
    }

    test("si el servidor no acepta el cambio, devuelve false y el rol queda como estaba") {
        val e = EntornoRoles()
        e.cargar()
        coEvery { e.api.asignarPermiso(3, 2) } returns Response.error(403, "".toResponseBody(null))
        coEvery { e.api.quitarPermiso(1, 1) } throws IOException("sin red")

        e.repo.asignarPermiso(3, 2) shouldBe false
        e.repo.quitarPermiso(1, 1) shouldBe false

        e.codigosDe(3) shouldBe emptyList()
        e.codigosDe(1) shouldBe listOf("RESERVA_SOLICITAR")
    }
})
