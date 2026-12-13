package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.model.uistate.LoginUiState
import com.example.vecinoszaror.repository.AuthRepository
import com.example.vecinoszaror.repository.ResultadoLogin
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private class EntornoAuth {
    val authRepo = mockk<AuthRepository>(relaxed = true)
    val expiraciones = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    init {
        every { authRepo.sesionExpirada } returns expiraciones
    }

    val vm = AuthViewModel(authRepo)

    fun escribir(email: String, clave: String) {
        vm.onEmailChange(email)
        vm.onClaveChange(clave)
    }

    /** Deja configurado un login correcto de tesorería. */
    fun loginCorrecto() {
        val sesion = SesionUsuario(
            usuario = Usuario(
                id = 7, nombre = "Tere", apellido = "Soto",
                email = "tesoreria@zaror.test", claveHash = "", rolId = 3
            ),
            rol = Rol(3, "TESORERIA", ""),
            permisos = setOf(Permisos.PAGO_REGISTRAR, Permisos.GASTO_REGISTRAR)
        )
        coEvery { authRepo.iniciarSesion("tesoreria@zaror.test", "demo1234") } returns ResultadoLogin.Exito(sesion)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("con el correo vacío muestra error y no consulta al servidor") {
        val e = EntornoAuth()
        e.escribir("", "demo1234")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.email shouldBe "Ingresa tu correo"
        coVerify(exactly = 0) { e.authRepo.iniciarSesion(any(), any()) }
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
        coVerify(exactly = 0) { e.authRepo.iniciarSesion(any(), any()) }
    }

    test("credenciales incorrectas dejan un error general y no abren sesión") {
        val e = EntornoAuth()
        coEvery { e.authRepo.iniciarSesion(any(), any()) } returns ResultadoLogin.CredencialesInvalidas
        e.escribir("vecino@zaror.test", "clave-mala")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.general shouldBe "Correo o clave incorrectos"
        e.vm.estado.value.cargando shouldBe false
        e.vm.sesion.value.shouldBeNull()
    }

    test("sin conexión con el servidor lo explica y no abre sesión") {
        val e = EntornoAuth()
        coEvery { e.authRepo.iniciarSesion(any(), any()) } returns ResultadoLogin.SinConexion
        e.escribir("vecino@zaror.test", "demo1234")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.general.shouldNotBeNull() shouldStartWith "No se pudo conectar con el servidor"
        e.vm.estado.value.cargando shouldBe false
        e.vm.sesion.value.shouldBeNull()
    }

    test("un error del servidor se informa sin abrir sesión") {
        val e = EntornoAuth()
        coEvery { e.authRepo.iniciarSesion(any(), any()) } returns ResultadoLogin.ErrorServidor
        e.escribir("vecino@zaror.test", "demo1234")
        e.vm.iniciarSesion()

        e.vm.estado.value.errores.general.shouldNotBeNull() shouldStartWith "El servidor no respondió"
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

    test("cerrarSesion elimina la sesión y el token") {
        val e = EntornoAuth()
        e.loginCorrecto()
        e.escribir("tesoreria@zaror.test", "demo1234")
        e.vm.iniciarSesion()
        e.vm.sesion.value.shouldNotBeNull()

        e.vm.cerrarSesion()

        e.vm.sesion.value.shouldBeNull()
        verify { e.authRepo.cerrarSesion() }
    }

    test("si el servidor rechaza el token, se cierra la sesión y el login avisa que expiró") {
        val e = EntornoAuth()
        e.loginCorrecto()
        e.escribir("tesoreria@zaror.test", "demo1234")
        e.vm.iniciarSesion()
        e.vm.sesion.value.shouldNotBeNull()

        e.expiraciones.tryEmit(Unit)

        e.vm.sesion.value.shouldBeNull()
        e.vm.estado.value.errores.general shouldBe "Tu sesión expiró. Inicia sesión nuevamente"
    }

    test("al escribir en un campo se limpia su error") {
        val e = EntornoAuth()
        e.vm.iniciarSesion() // formulario vacío -> errores
        e.vm.estado.value.errores.email shouldBe "Ingresa tu correo"

        e.vm.onEmailChange("a")

        e.vm.estado.value.errores.email.shouldBeNull()
    }
})