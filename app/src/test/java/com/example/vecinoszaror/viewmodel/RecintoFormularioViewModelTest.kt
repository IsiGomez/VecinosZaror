package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.Recinto
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.repository.RecintoRepository
import com.example.vecinoszaror.repository.ResultadoRecinto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private class EntornoFormulario {
    val repo = mockk<RecintoRepository>()
    val vm = RecintoFormularioViewModel(repo)

    fun llenarNuevo() {
        vm.nuevo()
        vm.onNombreChange("  Cancha  ")
        vm.onDescripcionChange("Cancha techada")
        vm.onCapacidadChange("30")
        vm.onTarifaChange("20000")
    }
}

private fun sesion(vararg permisos: String) = SesionUsuario(
    usuario = Usuario(id = 1, nombre = "Sofía", apellido = "Mena", email = "s@zaror.test", claveHash = "x", rolId = 2),
    rol = Rol(2, "SECRETARIA", ""),
    permisos = permisos.toSet()
)

@OptIn(ExperimentalCoroutinesApi::class)
class RecintoFormularioViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("sin el permiso RECINTO_GESTIONAR no envía nada") {
        val e = EntornoFormulario()
        e.llenarNuevo()

        e.vm.enviar(sesion())

        coVerify(exactly = 0) { e.repo.crear(any()) }
    }

    test("con datos inválidos marca los errores y no llama al servidor") {
        val e = EntornoFormulario()
        e.vm.nuevo()
        e.vm.onCapacidadChange("0")

        e.vm.enviar(sesion(Permisos.RECINTO_GESTIONAR))

        val errores = e.vm.estado.value.errores
        errores.nombre shouldBe "Escribe el nombre del recinto"
        errores.capacidad shouldBe "Ingresa una capacidad mayor a 0"
        errores.tarifa shouldBe "Ingresa la tarifa (0 si es gratis)"
        coVerify(exactly = 0) { e.repo.crear(any()) }
    }

    test("capacidad y tarifa solo aceptan números") {
        val e = EntornoFormulario()
        e.vm.nuevo()
        e.vm.onCapacidadChange("12abc")
        e.vm.onTarifaChange("$1.500")

        e.vm.estado.value.capacidad shouldBe "12"
        e.vm.estado.value.tarifa shouldBe "1500"
    }

    test("crea un recinto nuevo con el nombre recortado y cierra el formulario") {
        val e = EntornoFormulario()
        coEvery { e.repo.crear(any()) } returns ResultadoRecinto.Guardado
        e.llenarNuevo()

        e.vm.enviar(sesion(Permisos.RECINTO_GESTIONAR))

        coVerify {
            e.repo.crear(Recinto(nombre = "Cancha", descripcion = "Cancha techada", capacidadPersonas = 30, tarifaBase = 20_000))
        }
        e.vm.estado.value.abierto shouldBe false
    }

    test("nombre duplicado deja el mensaje y mantiene el formulario abierto") {
        val e = EntornoFormulario()
        coEvery { e.repo.crear(any()) } returns ResultadoRecinto.NombreDuplicado
        e.llenarNuevo()

        e.vm.enviar(sesion(Permisos.RECINTO_GESTIONAR))

        e.vm.estado.value.errores.general shouldBe "Ya existe un recinto con ese nombre."
        e.vm.estado.value.enviando shouldBe false
        e.vm.estado.value.abierto shouldBe true
    }

    test("sin conexión muestra el mensaje de conexión") {
        val e = EntornoFormulario()
        coEvery { e.repo.crear(any()) } returns ResultadoRecinto.SinConexion
        e.llenarNuevo()

        e.vm.enviar(sesion(Permisos.RECINTO_GESTIONAR))

        e.vm.estado.value.errores.general shouldBe "Sin conexión con el servidor. Inténtalo de nuevo."
    }

    test("al editar usa editar con el id del recinto y no crear") {
        val e = EntornoFormulario()
        coEvery { e.repo.editar(any()) } returns ResultadoRecinto.Guardado
        e.vm.editar(Recinto(id = 2, nombre = "Sala", descripcion = "", capacidadPersonas = 20, tarifaBase = 15_000))

        e.vm.enviar(sesion(Permisos.RECINTO_GESTIONAR))

        coVerify { e.repo.editar(match { it.id == 2L }) }
        coVerify(exactly = 0) { e.repo.crear(any()) }
    }
})