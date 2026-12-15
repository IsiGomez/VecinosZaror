package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.uistate.AvisosUiState
import com.example.vecinoszaror.repository.NotificacionRepository
import com.example.vecinoszaror.repository.mensajeDeError
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maneja la bandeja de avisos del usuario que inició sesión y su contador de no leídos. */
class AvisosViewModel(
    private val notificacionRepository: NotificacionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(AvisosUiState())
    val estado: StateFlow<AvisosUiState> = _estado.asStateFlow()

    // Tarea que escucha los avisos, se cancela al cambiar de usuario
    private var tareaEscucha: Job? = null

    // Sesión ya cargada: evita reiniciar la pantalla cada vez que se vuelve a ella
    private var sesionCargada: SesionUsuario? = null
    private var usuarioId: Long? = null

    /** Se llama al iniciar sesión */
    fun reiniciar() {
        tareaEscucha?.cancel()
        sesionCargada = null
        usuarioId = null
        notificacionRepository.limpiar()
        _estado.value = AvisosUiState()
    }

    /** Empieza a observar los avisos de este usuario y los pide al servidor. */
    fun cargar(sesion: SesionUsuario) {
        if (sesion == sesionCargada) {
            actualizar()
            return
        }
        sesionCargada = sesion
        tareaEscucha?.cancel()
        usuarioId = sesion.usuario.id
        _estado.value = AvisosUiState(cargando = true)

        tareaEscucha = viewModelScope.launch {
            combine(
                notificacionRepository.observarAvisos(),
                notificacionRepository.observarNoLeidos()
            ) { avisos, noLeidos -> avisos to noLeidos }
                .collect { (avisos, noLeidos) ->
                    _estado.update { it.copy(avisos = avisos, noLeidos = noLeidos) }
                }
        }
        actualizar()
    }

    fun actualizar() {
        val id = usuarioId ?: return
        viewModelScope.launch {
            val exito = notificacionRepository.sincronizar(id)
            _estado.update {
                it.copy(
                    cargando = false,
                    error = if (exito) null else "No se pudieron actualizar los avisos. Revisa tu conexión."
                )
            }
        }
    }

    fun actualizarContador() {
        if (usuarioId == null) return
        viewModelScope.launch { notificacionRepository.refrescarContador() }
    }

    fun marcarLeido(id: Long) {
        if (_estado.value.avisos.any { it.id == id && it.leida }) return
        viewModelScope.launch {
            val resultado = notificacionRepository.marcarLeida(id)
            _estado.update { it.copy(error = resultado.mensajeDeError("marcar el aviso como leído")) }
        }
    }

    fun marcarTodosLeidos() {
        if (usuarioId == null) return
        viewModelScope.launch {
            val resultado = notificacionRepository.marcarTodasLeidas()
            _estado.update { it.copy(error = resultado.mensajeDeError("marcar los avisos como leídos")) }
        }
    }
}
