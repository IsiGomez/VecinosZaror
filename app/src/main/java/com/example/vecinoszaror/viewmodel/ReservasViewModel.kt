package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.Reserva
import com.example.vecinoszaror.model.uistate.ReservasUiState
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.repository.ReservaRepository
import com.example.vecinoszaror.repository.mensajeDe
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maneja la lista de reservas, los perfiles ven lo que sus permisos le permiten */
class ReservasViewModel (
    private val reservaRepository: ReservaRepository
) : ViewModel() {
    private val _estado = MutableStateFlow(ReservasUiState())
    val estado: StateFlow<ReservasUiState> = _estado.asStateFlow()

    /** Mensajes de una sola vez para la pantalla. */
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    /** Escucha la base, se cancela al cambiar de usuario */
    private var tareaEscucha: Job? = null

    // Sesión ya cargada: evita reiniciar la pantalla cada vez que se vuelve a ella
    private var sesionCargada: SesionUsuario? = null

    /** Se llama al iniciar sesión */
    fun reiniciar() {
        tareaEscucha?.cancel()
        sesionCargada = null
        _estado.value = ReservasUiState()
    }

    /** Las reservas que corresponden a la sesión */
    fun cargar(sesion: SesionUsuario) {
        if (sesion == sesionCargada) return
        sesionCargada = sesion
        tareaEscucha?.cancel()
        val puedeVerTodas = sesion.tienePermiso(Permisos.RESERVA_VER_TODAS)
        _estado.value = ReservasUiState(cargando = true, puedeVerTodas = puedeVerTodas)

        val reservas = if (puedeVerTodas) {
            reservaRepository.observarTodas()
        } else {
            reservaRepository.observarPorUsuario(sesion.usuario.id)
        }

        tareaEscucha = viewModelScope.launch {
            reservas.collect { lista ->
                _estado.update { it.copy(reservas = lista, cargando = it.cargando && lista.isEmpty()) }
            }
        }
        sincronizar(sesion)
    }

    fun refrescar() {
        sesionCargada?.let { sincronizar(it) }
    }

    private fun sincronizar(sesion: SesionUsuario) {
        val puedeVerTodas = sesion.tienePermiso(Permisos.RESERVA_VER_TODAS)
        val puedeVerPropias = sesion.tienePermiso(Permisos.RESERVA_VER_PROPIAS)
        if (!puedeVerTodas && !puedeVerPropias) {
            _estado.update { it.copy(cargando = false) }
            return
        }
        _estado.update { it.copy(error = null) }
        viewModelScope.launch {
            val ok = if (puedeVerTodas) reservaRepository.sincronizarTodas()
            else reservaRepository.sincronizarMias()
            _estado.update {
                it.copy(cargando = false, error = if (ok) null else "No se pudieron actualizar las reservas")
            }
        }
    }

    /** Confirma o rechaza una reserva pendiente. */
    fun responder(reserva: Reserva, aceptar: Boolean, observacion: String?, sesion: SesionUsuario) {
        if (!sesion.tienePermiso(Permisos.RESERVA_GESTIONAR)) return
        viewModelScope.launch {
            val resultado = reservaRepository.responder(reserva.id, aceptar, observacion)
            _mensajes.send(
                mensajeDe(
                    resultado,
                    exito = if (aceptar) "Reserva confirmada" else "Reserva rechazada",
                    conflicto = "No se pudo actualizar: la reserva ya fue gestionada"
                )
            )
        }
    }

    fun cancelar(reserva: Reserva, observacion: String?, sesion: SesionUsuario) {
        if (!sesion.puedeCancelar(reserva)) return
        viewModelScope.launch {
            val resultado = reservaRepository.cancelar(reserva.id, observacion)
            _mensajes.send(
                mensajeDe(resultado, exito = "Reserva cancelada", conflicto = "No se pudo cancelar: la reserva ya terminó")
            )
        }
    }
}
