package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.SesionUsuario

sealed interface ResultadoLogin {
    data class Exito(val sesion: SesionUsuario) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    data object SinConexion : ResultadoLogin
    data object ErrorServidor : ResultadoLogin
}
