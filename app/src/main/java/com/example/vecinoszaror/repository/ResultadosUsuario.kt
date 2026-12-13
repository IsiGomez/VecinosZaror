package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.Usuario

sealed interface ResultadoUsuario {
    data class Guardado(val usuario: Usuario) : ResultadoUsuario
    data object EmailDuplicado : ResultadoUsuario
    data object SinPermiso : ResultadoUsuario

    data class Rechazado(val mensaje: String) : ResultadoUsuario
    data object SinConexion : ResultadoUsuario
    data object ErrorServidor : ResultadoUsuario
}

enum class ResultadoCambioClave {
    Cambiada,
    ClaveActualIncorrecta,
    SinConexion,
    ErrorServidor
}

enum class ResultadoSolicitudClave {
    Enviada,
    SinConexion,
    ErrorServidor
}
