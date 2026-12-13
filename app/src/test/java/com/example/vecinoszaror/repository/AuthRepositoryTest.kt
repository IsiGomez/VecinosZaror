package com.example.vecinoszaror.repository

import com.example.vecinoszaror.database.dao.UsuarioDao
import com.example.vecinoszaror.remote.AuthApi
import com.example.vecinoszaror.remote.LoginRequestDto
import com.example.vecinoszaror.remote.LoginResponseDto
import com.example.vecinoszaror.remote.SesionToken
import com.example.vecinoszaror.remote.UsuarioSesionDto
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

private class EntornoAuthRepo {
    val api = mockk<AuthApi>()
    val dao = mockk<UsuarioDao>(relaxed = true)
    val repo = AuthRepository(api, dao)

    init {
        coEvery { dao.obtenerPorId(any()) } returns null
    }
}

private val respuestaOk = LoginResponseDto(
    token = "jwt-123",
    usuario = UsuarioSesionDto(
        id = 4, nombre = "Directiva", apellido = "Demo", email = "directiva@zaror.test",
        telefono = null, rolId = 4, rolNombre = "DIRECTIVA", activo = true, fechaCreacion = 1_000
    ),
    permisos = listOf("USUARIO_GESTIONAR", "RESERVA_GESTIONAR")
)

class AuthRepositoryTest : FunSpec({

    afterEach { SesionToken.limpiar() }

    test("un login correcto guarda el token y arma la sesión con el rol y los permisos del backend") {
        val e = EntornoAuthRepo()
        coEvery { e.api.login(LoginRequestDto("directiva@zaror.test", "demo1234")) } returns Response.success(respuestaOk)

        val resultado = e.repo.iniciarSesion("  Directiva@Zaror.test ", "demo1234")

        val sesion = resultado.shouldBeInstanceOf<ResultadoLogin.Exito>().sesion
        SesionToken.obtener() shouldBe "jwt-123"
        sesion.usuario.id shouldBe 4
        sesion.usuario.email shouldBe "directiva@zaror.test"
        sesion.rol.nombre shouldBe "DIRECTIVA"
        sesion.permisos shouldBe setOf("USUARIO_GESTIONAR", "RESERVA_GESTIONAR")
        coVerify { e.dao.insertar(match { it.id == 4L && it.claveHash == "" }) }
    }

    test("un 401 son credenciales inválidas y no deja token") {
        val e = EntornoAuthRepo()
        coEvery { e.api.login(any()) } returns Response.error(401, "".toResponseBody(null))

        e.repo.iniciarSesion("vecino@zaror.test", "mala-clave") shouldBe ResultadoLogin.CredencialesInvalidas
        SesionToken.obtener().shouldBeNull()
    }

    test("un 500 del servidor es un error del servidor") {
        val e = EntornoAuthRepo()
        coEvery { e.api.login(any()) } returns Response.error(500, "".toResponseBody(null))

        e.repo.iniciarSesion("vecino@zaror.test", "demo1234") shouldBe ResultadoLogin.ErrorServidor
        SesionToken.obtener().shouldBeNull()
    }

    test("una respuesta exitosa sin cuerpo es un error del servidor") {
        val e = EntornoAuthRepo()
        coEvery { e.api.login(any()) } returns Response.success<LoginResponseDto>(null)

        e.repo.iniciarSesion("vecino@zaror.test", "demo1234") shouldBe ResultadoLogin.ErrorServidor
    }

    test("sin red ni servidor es un problema de conexión") {
        val e = EntornoAuthRepo()
        coEvery { e.api.login(any()) } throws IOException("sin red")

        e.repo.iniciarSesion("vecino@zaror.test", "demo1234") shouldBe ResultadoLogin.SinConexion
        SesionToken.obtener().shouldBeNull()
    }

    test("cerrarSesion borra el token") {
        val e = EntornoAuthRepo()
        SesionToken.guardar("jwt-123")

        e.repo.cerrarSesion()

        SesionToken.obtener().shouldBeNull()
    }
})
