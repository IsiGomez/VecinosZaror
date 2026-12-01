package com.example.vecinoszaror.model.uistate

import com.example.vecinoszaror.remote.CotizacionDto

data class IndicadoresUiState(
    val cargando: Boolean = true,
    val indicadores: List<CotizacionDto>? = null,
    val error: String? = null
)