package com.example.vecinoszaror.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object SesionToken {

    @Volatile
    private var token: String? = null

    private val _sesionExpirada = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val sesionExpirada: SharedFlow<Unit> = _sesionExpirada.asSharedFlow()

    fun guardar(nuevo: String) {
        token = nuevo
    }

    fun obtener(): String? = token

    fun limpiar() {
        token = null
    }

    fun avisarSesionExpirada() {
        _sesionExpirada.tryEmit(Unit)
    }
}
