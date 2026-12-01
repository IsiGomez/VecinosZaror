package com.example.vecinoszaror.repository

sealed interface ResultadoRecinto {
    data object Guardado : ResultadoRecinto
    data object NombreDuplicado : ResultadoRecinto
    data object SinConexion : ResultadoRecinto
    data object ErrorServidor : ResultadoRecinto
}