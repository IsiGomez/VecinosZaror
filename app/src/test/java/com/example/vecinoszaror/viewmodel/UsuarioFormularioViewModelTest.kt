package com.example.vecinoszaror.viewmodel

import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.repository.ResultadoUsuario
import com.example.vecinoszaror.repository.RolPermisoRepository
import com.example.vecinoszaror.repository.UsuarioRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private val rolVecino = Rol(1, "VECINO", "")
private val rolDirectiva = Rol(4, "DIRECTIVA", "")

private val directiva = SesionUsuario(
    usuario = Usuario(id = 4, nombre = "Directiva", apellido = "Demo", email = "directiva@zaror.test", claveHash = "", rolId = 4),
    rol = rolDirectiva,
    permisos = setOf(Permisos.USUARIO_GESTIONAR)
)

private val vecinoSinPermiso = SesionUsuario(
    usuario = Usuario(id = 1, nombre = "Vecina", apellido = "Demo", email = "vecino@zaror.test", claveHash = "", rolId = 1),
    rol = rolVecino,
    permisos = emptySet()
)

private class EntornoFormularioUser {
    val usuarios = mockk<UsuarioRepository>()
    val roles = mockk<RolPermisoRepository>()

    init {
        every { roles.observarRoles() } returns flowOf(listOf(rolVecino, rolDirectiva))
    }

    val vm = UsuarioFormularioViewModel(usuarios, roles)

    fun llenarNuevo() {
        vm.nuevo()
        vm.onNombreChange("Ana")
        vm.onApellidoChange("Pérez")
        vm.onEmailChange("ana@zaror.test")
        vm.onClaveChange("clave123")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class UsuarioFormularioViewModelTest : FunSpec({

    beforeEach { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterEach { Dispatchers.resetMain() }

    test("al crear un usuario nuevo el formulario parte con el primer rol") {
        val e = EntornoFormularioUser()

        e.vm.nuevo()

        e.vm.estado.value.abierto shouldBe true
        e.vm.estado.value.rolId shouldBe 1L
    }

    test("quien no administra usuarios no puede enviar nada") {
        val e = EntornoFormularioUser()
        e.llenarNuevo()

        e.vm.enviar(vecinoSinPermiso)

        coVerify(exactly = 0) { e.usuarios.registrar(any(), any(), any(), any(), any(), any()) }
    }

    test("un correo sin formato válido o una clave corta se corrigen antes de enviar") {
        val e = EntornoFormularioUser()
        e.vm.nuevo()
        e.vm.onNombreChange("Ana")
        e.vm.onApellidoChange("Pérez")
        e.vm.onEmailChange("correo-malo")
        e.vm.onClaveChange("123")

        e.vm.enviar(directiva)

        e.vm.estado.value.errores.email shouldBe "Ingresa un correo válido"
        e.vm.estado.value.errores.clave shouldBe "La clave debe tener al menos 6 caracteres"
        coVerify(exactly = 0) { e.usuarios.registrar(any(), any(), any(), any(), any(), any()) }
    }

    test("crear un usuario correctamente cierra el formulario") {
        val e = EntornoFormularioUser()
        val creado = Usuario(id = 10, nombre = "Ana", apellido = "Pérez", email = "ana@zaror.test", claveHash = "", rolId = 1)
        coEvery { e.usuarios.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) } returns
                ResultadoUsuario.Guardado(creado)
        e.llenarNuevo()

        e.vm.enviar(directiva)

        e.vm.estado.value.abierto shouldBe false
        coVerify { e.usuarios.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) }
    }

    test("un correo repetido deja el formulario abierto con un mensaje") {
        val e = EntornoFormularioUser()
        coEvery { e.usuarios.registrar(any(), any(), any(), any(), any(), any()) } returns ResultadoUsuario.EmailDuplicado
        e.llenarNuevo()

        e.vm.enviar(directiva)

        e.vm.estado.value.abierto shouldBe true
        e.vm.estado.value.enviando shouldBe false
        e.vm.estado.value.errores.general shouldBe "Ese correo ya lo usa otra persona."
    }

    test("sin conexión deja el formulario abierto y explica el problema") {
        val e = EntornoFormularioUser()
        coEvery { e.usuarios.registrar(any(), any(), any(), any(), any(), any()) } returns ResultadoUsuario.SinConexion
        e.llenarNuevo()

        e.vm.enviar(directiva)

        e.vm.estado.value.abierto shouldBe true
        e.vm.estado.value.errores.general shouldBe "Sin conexión con el servidor. Inténtalo de nuevo."
    }

    test("si el servidor rechaza los datos, se muestra su explicación") {
        val e = EntornoFormularioUser()
        coEvery { e.usuarios.registrar(any(), any(), any(), any(), any(), any()) } returns
                ResultadoUsuario.Rechazado("El teléfono no es válido")
        e.llenarNuevo()

        e.vm.enviar(directiva)

        e.vm.estado.value.errores.general shouldBe "El teléfono no es válido"
    }

    test("quien se edita a sí mismo no puede cambiar su rol ni desactivarse") {
        val e = EntornoFormularioUser()
        val yo = directiva.usuario
        coEvery { e.usuarios.editar(any(), any()) } returns ResultadoUsuario.Guardado(yo)
        e.vm.editar(yo, directiva)

        // Intenta cambiarse a Vecino y desactivarse
        e.vm.onRolChange(1)
        e.vm.onActivoChange(false)
        e.vm.enviar(directiva)

        coVerify { e.usuarios.editar(match { it.id == 4L && it.rolId == 4L && it.activo }, null) }
    }

    test("al editar a otra persona sí se pueden cambiar el rol y el estado, y la clave solo si se escribe") {
        val e = EntornoFormularioUser()
        val otra = Usuario(id = 1, nombre = "Vecina", apellido = "Demo", email = "vecino@zaror.test", claveHash = "", rolId = 1)
        coEvery { e.usuarios.editar(any(), any()) } returns ResultadoUsuario.Guardado(otra)
        e.vm.editar(otra, directiva)

        e.vm.onRolChange(4)
        e.vm.onActivoChange(false)
        e.vm.enviar(directiva)

        coVerify { e.usuarios.editar(match { it.id == 1L && it.rolId == 4L && !it.activo }, null) }

        e.vm.editar(otra, directiva)
        e.vm.onClaveChange("nueva1234")
        e.vm.enviar(directiva)

        coVerify { e.usuarios.editar(match { it.id == 1L }, "nueva1234") }
    }
})
