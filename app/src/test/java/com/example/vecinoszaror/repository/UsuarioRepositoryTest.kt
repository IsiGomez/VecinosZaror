package com.example.vecinoszaror.repository

import com.example.vecinoszaror.database.dao.UsuarioDao
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.remote.MensajeDto
import com.example.vecinoszaror.remote.OlvidoClaveDto
import com.example.vecinoszaror.remote.PerfilDto
import com.example.vecinoszaror.remote.UsuarioCrearDto
import com.example.vecinoszaror.remote.UsuarioEditarDto
import com.example.vecinoszaror.remote.UsuarioSesionDto
import com.example.vecinoszaror.remote.UsuariosApi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private class EntornoUsuarios {
    val api = mockk<UsuariosApi>()
    val dao = mockk<UsuarioDao>(relaxed = true)
    val repo = UsuarioRepository(api, dao)

    init {
        coEvery { dao.obtenerPorId(any()) } returns null
    }
}

private fun usuarioDto(id: Long = 10, nombre: String = "Ana", email: String = "ana@zaror.test", rolId: Long = 1) =
    UsuarioSesionDto(
        id = id, nombre = nombre, apellido = "Pérez", email = email, telefono = null,
        rolId = rolId, rolNombre = "VECINO", activo = true, fechaCreacion = 1_000
    )

private fun <T> error(codigo: Int, json: String = ""): Response<T> =
    Response.error(codigo, json.toResponseBody("application/json".toMediaType()))

class UsuarioRepositoryTest : FunSpec({

    test("sincronizar llena la lista con los usuarios del servidor") {
        val e = EntornoUsuarios()
        coEvery { e.api.listar() } returns Response.success(listOf(usuarioDto(1), usuarioDto(2, "Luis", "luis@zaror.test")))

        e.repo.sincronizar() shouldBe true

        e.repo.observarUsuarios().first().map { it.id } shouldBe listOf(1L, 2L)
    }

    test("sincronizar sin permiso o con error del servidor devuelve false y no toca la lista") {
        val e = EntornoUsuarios()
        coEvery { e.api.listar() } returns error(403)

        e.repo.sincronizar() shouldBe false
        e.repo.observarUsuarios().first() shouldBe emptyList()
    }

    test("sincronizar sin conexión devuelve false") {
        val e = EntornoUsuarios()
        coEvery { e.api.listar() } throws IOException("sin red")

        e.repo.sincronizar() shouldBe false
    }


    test("registrar envía los datos limpios, agrega al usuario a la lista y lo copia a la base local") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } returns Response.success(usuarioDto())

        val resultado = e.repo.registrar(" Ana ", "Pérez", " Ana@Zaror.test ", "", "clave123", 1)

        resultado.shouldBeInstanceOf<ResultadoUsuario.Guardado>().usuario.id shouldBe 10
        coVerify {
            e.api.crear(UsuarioCrearDto("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1))
        }
        e.repo.observarUsuarios().first().map { it.id } shouldBe listOf(10L)
        coVerify { e.dao.insertar(match { it.id == 10L && it.claveHash == "" }) }
    }

    test("registrar con un correo repetido (409) devuelve EmailDuplicado") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } returns error(409)

        e.repo.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) shouldBe ResultadoUsuario.EmailDuplicado
        e.repo.observarUsuarios().first() shouldBe emptyList()
    }

    test("registrar sin permiso (403) devuelve SinPermiso") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } returns error(403)

        e.repo.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) shouldBe ResultadoUsuario.SinPermiso
    }

    test("registrar con datos que el servidor rechaza (400) devuelve su mensaje") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } returns
                error(400, """[{"error":"telefono","mensaje":"El teléfono no es válido"}]""")

        val resultado = e.repo.registrar("Ana", "Pérez", "ana@zaror.test", "abc", "clave123", 1)

        resultado shouldBe ResultadoUsuario.Rechazado("El teléfono no es válido")
    }

    test("registrar sin conexión devuelve SinConexion") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } throws IOException("sin red")

        e.repo.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) shouldBe ResultadoUsuario.SinConexion
    }

    test("registrar con un 500 devuelve ErrorServidor") {
        val e = EntornoUsuarios()
        coEvery { e.api.crear(any()) } returns error(500)

        e.repo.registrar("Ana", "Pérez", "ana@zaror.test", null, "clave123", 1) shouldBe ResultadoUsuario.ErrorServidor
    }


    test("editar reemplaza al usuario en la lista y envía la clave nueva solo si hay") {
        val e = EntornoUsuarios()
        coEvery { e.api.listar() } returns Response.success(listOf(usuarioDto(1), usuarioDto(2, "Luis", "luis@zaror.test")))
        e.repo.sincronizar()
        coEvery { e.api.editar(2, any()) } returns Response.success(usuarioDto(2, "Luis Alberto", "luis@zaror.test", rolId = 3))

        val editado = Usuario(
            id = 2, nombre = "Luis Alberto", apellido = "Pérez", email = "luis@zaror.test",
            claveHash = "", rolId = 3, activo = true
        )
        val resultado = e.repo.editar(editado, nuevaClave = null)

        resultado.shouldBeInstanceOf<ResultadoUsuario.Guardado>()
        coVerify {
            e.api.editar(2, UsuarioEditarDto("Luis Alberto", "Pérez", "luis@zaror.test", null, 3, true, null))
        }
        e.repo.observarUsuarios().first().first { it.id == 2L }.nombre shouldBe "Luis Alberto"
        e.repo.observarUsuarios().first().size shouldBe 2
    }


    test("actualizarPerfil devuelve el usuario que guardó el servidor") {
        val e = EntornoUsuarios()
        coEvery { e.api.actualizarPerfil(10, PerfilDto("Ana María", "Pérez", "+56 9 1234 5678")) } returns
                Response.success(usuarioDto(nombre = "Ana María"))

        val usuario = e.repo.actualizarPerfil(10, " Ana María ", "Pérez", "+56 9 1234 5678")

        usuario.shouldNotBeNull().nombre shouldBe "Ana María"
    }

    test("actualizarPerfil devuelve null si el servidor lo rechaza o no hay conexión") {
        val e = EntornoUsuarios()
        coEvery { e.api.actualizarPerfil(any(), any()) } returns error(500)
        e.repo.actualizarPerfil(10, "Ana", "Pérez", null).shouldBeNull()

        coEvery { e.api.actualizarPerfil(any(), any()) } throws IOException("sin red")
        e.repo.actualizarPerfil(10, "Ana", "Pérez", null).shouldBeNull()
    }


    test("cambiarClave correcto") {
        val e = EntornoUsuarios()
        coEvery { e.api.cambiarClave(10, any()) } returns Response.success(Unit)

        e.repo.cambiarClave(10, "vieja1234", "nueva1234") shouldBe ResultadoCambioClave.Cambiada
    }

    test("cambiarClave con la clave actual equivocada (400 del servidor)") {
        val e = EntornoUsuarios()
        coEvery { e.api.cambiarClave(10, any()) } returns
                error(400, """{"error":"Solicitud inválida","mensaje":"La clave actual es incorrecta"}""")

        e.repo.cambiarClave(10, "mala", "nueva1234") shouldBe ResultadoCambioClave.ClaveActualIncorrecta
    }

    test("cambiarClave con otro 400 no se toma como clave actual equivocada") {
        val e = EntornoUsuarios()
        coEvery { e.api.cambiarClave(10, any()) } returns
                error(400, """[{"error":"claveNueva","mensaje":"La clave nueva debe tener entre 6 y 72 caracteres"}]""")

        e.repo.cambiarClave(10, "vieja1234", "123") shouldBe ResultadoCambioClave.ErrorServidor
    }

    test("cambiarClave sin conexión") {
        val e = EntornoUsuarios()
        coEvery { e.api.cambiarClave(10, any()) } throws IOException("sin red")

        e.repo.cambiarClave(10, "vieja1234", "nueva1234") shouldBe ResultadoCambioClave.SinConexion
    }


    test("solicitarNuevaClave enviada") {
        val e = EntornoUsuarios()
        coEvery { e.api.olvidoClave(OlvidoClaveDto("ana@zaror.test")) } returns Response.success(MensajeDto("ok"))

        e.repo.solicitarNuevaClave(" ana@zaror.test ") shouldBe ResultadoSolicitudClave.Enviada
    }

    test("solicitarNuevaClave sin conexión o con error del servidor") {
        val e = EntornoUsuarios()
        coEvery { e.api.olvidoClave(any()) } throws IOException("sin red")
        e.repo.solicitarNuevaClave("ana@zaror.test") shouldBe ResultadoSolicitudClave.SinConexion

        coEvery { e.api.olvidoClave(any()) } returns error(500)
        e.repo.solicitarNuevaClave("ana@zaror.test") shouldBe ResultadoSolicitudClave.ErrorServidor
    }
})
