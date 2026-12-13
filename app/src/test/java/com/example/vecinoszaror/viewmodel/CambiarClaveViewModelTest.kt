package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.repository.ResultadoCambioClave
import com.example.vecinoszaror.repository.UsuarioRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private val sesionVecino = SesionUsuario(
    usuario = Usuario(id = 7, nombre = "Vecina", apellido = "Demo", email = "vecino@zaror.test", claveHash = "", rolId = 1),
    rol = Rol(1, "VECINO", ""),
    permisos = emptySet()
)

private class EntornoCambiarClave {
    val repo = mockk<UsuarioRepository>()
    val vm = CambiarClaveViewModel(repo)

    fun escribir(actual: String, nueva: String, confirmacion: String) {
        vm.onActualChange(actual)
        vm.onNuevaChange(nueva)
        vm.onConfirmacionChange(confirmacion)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CambiarClaveViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("si la confirmación no coincide, avisa y no consulta al servidor") {
        val e = EntornoCambiarClave()
        e.escribir("vieja1234", "nueva1234", "otra-cosa")

        e.vm.cambiar(sesionVecino)

        e.vm.estado.value.errores.confirmacion shouldBe "Las claves no coinciden"
        coVerify(exactly = 0) { e.repo.cambiarClave(any(), any(), any()) }
    }

    test("la clave nueva no puede ser igual a la actual ni demasiado corta") {
        val e = EntornoCambiarClave()
        e.escribir("vieja1234", "vieja1234", "vieja1234")
        e.vm.cambiar(sesionVecino)
        e.vm.estado.value.errores.nueva shouldBe "Debe ser distinta a la actual"

        e.escribir("vieja1234", "123", "123")
        e.vm.cambiar(sesionVecino)
        e.vm.estado.value.errores.nueva.shouldNotBeNull() shouldStartWith "Debe tener al menos"
    }

    test("un cambio correcto deja el formulario en estado cambiada") {
        val e = EntornoCambiarClave()
        coEvery { e.repo.cambiarClave(7, "vieja1234", "nueva1234") } returns ResultadoCambioClave.Cambiada
        e.escribir("vieja1234", "nueva1234", "nueva1234")

        e.vm.cambiar(sesionVecino)

        e.vm.estado.value.cambiada shouldBe true
        e.vm.estado.value.guardando shouldBe false
    }

    test("si el servidor dice que la clave actual no es correcta, el error queda en ese campo") {
        val e = EntornoCambiarClave()
        coEvery { e.repo.cambiarClave(any(), any(), any()) } returns ResultadoCambioClave.ClaveActualIncorrecta
        e.escribir("mala-clave", "nueva1234", "nueva1234")

        e.vm.cambiar(sesionVecino)

        e.vm.estado.value.errores.actual shouldBe "La clave actual no es correcta"
        e.vm.estado.value.cambiada shouldBe false
        e.vm.estado.value.guardando shouldBe false
    }

    test("sin conexión muestra un error general y deja intentar de nuevo") {
        val e = EntornoCambiarClave()
        coEvery { e.repo.cambiarClave(any(), any(), any()) } returns ResultadoCambioClave.SinConexion
        e.escribir("vieja1234", "nueva1234", "nueva1234")

        e.vm.cambiar(sesionVecino)

        e.vm.estado.value.errores.general.shouldNotBeNull() shouldStartWith "Sin conexión"
        e.vm.estado.value.guardando shouldBe false
        e.vm.estado.value.cambiada shouldBe false
    }

    test("al escribir se limpian los errores") {
        val e = EntornoCambiarClave()
        coEvery { e.repo.cambiarClave(any(), any(), any()) } returns ResultadoCambioClave.SinConexion
        e.escribir("vieja1234", "nueva1234", "nueva1234")
        e.vm.cambiar(sesionVecino)

        e.vm.onActualChange("otra")

        e.vm.estado.value.errores.general.shouldBeNull()
    }
})
