package com.example.vecinoszaror.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.uistate.IndicadoresUiState
import com.example.vecinoszaror.repository.IndicadoresRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Carga los indicadores económicos desde la API externa. */
class IndicadoresViewModel(
    private val repository: IndicadoresRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(IndicadoresUiState())
    val estado: StateFlow<IndicadoresUiState> = _estado.asStateFlow()

    init { cargar() }

    fun cargar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            repository.obtener()
                .onSuccess { r -> _estado.update { it.copy(cargando = false, indicadores = r) } }
                .onFailure { e ->
                    Log.e("Indicadores", "Falló la carga", e)
                    _estado.update { it.copy(cargando = false, error = "No se pudieron cargar los indicadores") }
                }
        }
    }
}