package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.ReservaConDetalle

/** Resultado de confirmar, rechazar o cancelar una reserva. */
sealed interface ResultadoAccionReserva {
    data object Exito : ResultadoAccionReserva

    data class Conflicto(val mensaje: String?) : ResultadoAccionReserva
    data object SinPermiso : ResultadoAccionReserva
    data object NoEncontrada : ResultadoAccionReserva
    data object SinConexion : ResultadoAccionReserva
    data object ErrorServidor : ResultadoAccionReserva
}

/** Resultado de consultar qué horarios de un recinto están ocupados. */
sealed interface ResultadoOcupacion {
    data class Datos(val reservas: List<ReservaConDetalle>) : ResultadoOcupacion
    data object SinPermiso : ResultadoOcupacion
    data object SinConexion : ResultadoOcupacion
    data object ErrorServidor : ResultadoOcupacion
}

fun mensajeDe(resultado: ResultadoAccionReserva, exito: String, conflicto: String): String = when (resultado) {
    ResultadoAccionReserva.Exito -> exito
    is ResultadoAccionReserva.Conflicto -> resultado.mensaje ?: conflicto
    ResultadoAccionReserva.SinPermiso -> "No tienes permiso para hacer esto"
    ResultadoAccionReserva.NoEncontrada -> "La reserva ya no existe"
    ResultadoAccionReserva.SinConexion -> "Sin conexión con el servidor"
    ResultadoAccionReserva.ErrorServidor -> "Ocurrió un error en el servidor. Intenta nuevamente"
}
