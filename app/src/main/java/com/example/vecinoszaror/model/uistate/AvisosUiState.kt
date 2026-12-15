package com.example.vecinoszaror.model.uistate

import com.example.vecinoszaror.model.Notificacion

/** Estado de la pantalla de avisos. */
data class AvisosUiState(
    val avisos: List<Notificacion> = emptyList(),
    val cargando: Boolean = true,
    val noLeidos: Int = 0,
    val error: String? = null
)
