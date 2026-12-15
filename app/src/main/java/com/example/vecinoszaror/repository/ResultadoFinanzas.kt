package com.example.vecinoszaror.repository

sealed interface ResultadoFinanzas {
    data class Guardado(val id: Long) : ResultadoFinanzas

    data class Rechazado(val mensaje: String) : ResultadoFinanzas

    data object SinPermiso : ResultadoFinanzas

    data object SinConexion : ResultadoFinanzas

    data object ErrorServidor : ResultadoFinanzas
}

fun ResultadoFinanzas.mensajeDeError(accion: String): String? = when (this) {
    is ResultadoFinanzas.Guardado -> null
    is ResultadoFinanzas.Rechazado -> mensaje
    ResultadoFinanzas.SinPermiso -> "Tu rol no tiene permiso para $accion."
    ResultadoFinanzas.SinConexion -> "No hay conexión con el servidor. Revisa tu red e intenta de nuevo."
    ResultadoFinanzas.ErrorServidor -> "El servidor no pudo $accion. Intenta de nuevo más tarde."
}
