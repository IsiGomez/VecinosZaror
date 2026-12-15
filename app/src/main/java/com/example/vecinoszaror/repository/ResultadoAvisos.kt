package com.example.vecinoszaror.repository

sealed interface ResultadoAvisos {
    /** [cantidad] es a cuántas personas llegó un aviso. */
    data class Exito(val cantidad: Int = 0) : ResultadoAvisos

    data class Rechazado(val mensaje: String) : ResultadoAvisos

    data object SinPermiso : ResultadoAvisos

    data object SinConexion : ResultadoAvisos

    data object ErrorServidor : ResultadoAvisos
}

fun ResultadoAvisos.mensajeDeError(accion: String): String? = when (this) {
    is ResultadoAvisos.Exito -> null
    is ResultadoAvisos.Rechazado -> mensaje
    ResultadoAvisos.SinPermiso -> "Tu rol no tiene permiso para $accion."
    ResultadoAvisos.SinConexion -> "No hay conexión con el servidor. Revisa tu red e intenta de nuevo."
    ResultadoAvisos.ErrorServidor -> "El servidor no pudo $accion. Intenta de nuevo más tarde."
}
