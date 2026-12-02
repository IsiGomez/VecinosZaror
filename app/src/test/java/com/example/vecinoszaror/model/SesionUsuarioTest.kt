package com.example.vecinoszaror.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SesionUsuarioTest {

    private fun sesion(rol: String, usuarioId: Long, vararg permisos: String) = SesionUsuario(
        usuario = Usuario(
            id = usuarioId, nombre = "Ana", apellido = "Pérez",
            email = "ana@zaror.test", claveHash = "hash", rolId = 1
        ),
        rol = Rol(id = 1, nombre = rol, descripcion = ""),
        permisos = permisos.toSet()
    )

    private fun reservaDe(usuarioId: Long) = Reserva(
        usuarioId = usuarioId, recintoId = 1, fechaHoraInicio = 1_000, fechaHoraFin = 2_000,
        motivo = "Cumpleaños", numeroAsistentes = 10
    )

    @Test
    fun `tienePermiso es true solo para los permisos del rol`() {
        val s = sesion("TESORERIA", 1, Permisos.PAGO_REGISTRAR)
        assertTrue(s.tienePermiso(Permisos.PAGO_REGISTRAR))
        assertFalse(s.tienePermiso(Permisos.RECINTO_GESTIONAR))
    }

    @Test
    fun `un vecino puede cancelar su propia reserva`() {
        val s = sesion("VECINO", 5, Permisos.RESERVA_CANCELAR_PROPIA)
        assertTrue(s.puedeCancelar(reservaDe(usuarioId = 5)))
    }

    @Test
    fun `un vecino no puede cancelar la reserva de otra persona`() {
        val s = sesion("VECINO", 5, Permisos.RESERVA_CANCELAR_PROPIA)
        assertFalse(s.puedeCancelar(reservaDe(usuarioId = 9)))
    }

    @Test
    fun `quien gestiona reservas puede cancelar cualquiera`() {
        val s = sesion("SECRETARIA", 2, Permisos.RESERVA_GESTIONAR)
        assertTrue(s.puedeCancelar(reservaDe(usuarioId = 9)))
    }

    @Test
    fun `nombreRol muestra el nombre legible`() {
        assertEquals("Tesorería", sesion("TESORERIA", 1).nombreRol)
        assertEquals("Vecino/a", sesion("VECINO", 1).nombreRol)
    }
}