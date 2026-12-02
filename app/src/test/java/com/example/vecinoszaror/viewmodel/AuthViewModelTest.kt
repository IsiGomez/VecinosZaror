package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Permiso
import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.RolConPermisos
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.model.uistate.LoginUiState
import com.example.vecinoszaror.repository.RolPermisoRepository
import com.example.vecinoszaror.repository.UsuarioRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private class EntornoAuth {
    val usuarioRepo = mockk<UsuarioRepository>()
    val rolRepo = mockk<RolPermisoRepository>()
    val vm = AuthViewModel(usuarioRepo, rolRepo)

    fun escribir(email: String, clave: String) {
        vm.onEmailChange(email)
        vm.onClaveChange(clave)
    }

    /** Deja configurado un login correcto de tesorería. */
    fun loginCorrecto() {
        val usuario = Usuario(
            id = 7, nombre = "Tere", apellido = "Soto",
            email = "tesoreria@zaror.test", claveHash = "x", rolId = 3
        )
        val permisos = listOf(
            Permiso(1, Permisos.PAGO_REGISTRAR, "Registrar pagos", "FINANZAS"),
            Permiso(2, Permisos.GASTO_REGISTRAR, "Registrar gastos", "FINANZAS")
        )
        coEvery { usuarioRepo.iniciarSesion("tesoreria@zaror.test", "demo1234") } returns usuario
        coEvery { rolRepo.obtenerRolConPermisos(3) } returns
                RolConPermisos(Rol(3, "TESORERIA", "Maneja las finanzas"), permisos)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("con el correo vacío muestra error y no consulta la base") {
        val e = EntornoAuth()
        e.escribir("", "demo1234")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.email shouldBe "Ingresa tu correo"
        coVerify(exactly = 0) { e.usuarioRepo.iniciarSesion(any(), any()) }
    }

    test("con un correo sin formato válido muestra error de formato") {
        val e = EntornoAuth()
        e.escribir("correo-malo", "demo1234")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.email shouldBe "El correo no es válido"
    }

    test("con una clave corta muestra el mínimo de caracteres") {
        val e = EntornoAuth()
        e.escribir("vecino@zaror.test", "123")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.clave shouldBe "La clave debe tener al menos 6 caracteres"
        coVerify(exactly = 0) { e.usuarioRepo.iniciarSesion(any(), any()) }
    }

    test("credenciales incorrectas dejan un error general y no abren sesión") {
        val e = EntornoAuth()
        coEvery { e.usuarioRepo.iniciarSesion(any(), any()) } returns null
        e.escribir("vecino@zaror.test", "clave-mala")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.general shouldBe "Correo o clave incorrectos"
        e.vm.estado.value.cargando shouldBe false
        e.vm.sesion.value.shouldBeNull()
    }

    test("un login correcto abre la sesión con su rol y permisos") {
        val e = EntornoAuth()
        e.loginCorrecto()
        e.escribir("tesoreria@zaror.test", "demo1234")
        e.vm.iniciarSesion()

        val sesion = e.vm.sesion.value.shouldNotBeNull()
        sesion.usuario.id shouldBe 7
        sesion.nombreRol shouldBe "Tesorería"
        sesion.permisos shouldBe setOf(Permisos.PAGO_REGISTRAR, Permisos.GASTO_REGISTRAR)
        e.vm.estado.value shouldBe LoginUiState() // el formulario queda limpio
    }

    test("cerrarSesion elimina la sesión") {
        val e = EntornoAuth()
        e.loginCorrecto()
        e.escribir("tesoreria@zaror.test", "demo1234")
        e.vm.iniciarSesion()
        e.vm.sesion.value.shouldNotBeNull()

        e.vm.cerrarSesion()

        e.vm.sesion.value.shouldBeNull()
    }

    test("al escribir en un campo se limpia su error") {
        val e = EntornoAuth()
        e.vm.iniciarSesion() // formulario vacío -> errores
        e.vm.estado.value.errores.email shouldBe "Ingresa tu correo"

        e.vm.onEmailChange("a")

        e.vm.estado.value.errores.email.shouldBeNull()
    }
})