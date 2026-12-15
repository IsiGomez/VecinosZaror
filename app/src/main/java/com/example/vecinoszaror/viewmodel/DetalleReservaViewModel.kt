package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.uistate.DetalleReservaUiState
import com.example.vecinoszaror.model.EstadoReserva
import com.example.vecinoszaror.model.Permisos
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.repository.FinanzasRepository
import com.example.vecinoszaror.repository.ReservaRepository
import com.example.vecinoszaror.repository.UsuarioRepository
import com.example.vecinoszaror.repository.mensajeDe
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Detalle de una reserva: sus datos, cuánto se ha pagado y quién la gestionó. */
class DetalleReservaViewModel(
    private val reservaRepository: ReservaRepository,
    private val finanzasRepository: FinanzasRepository,
    private val usuarioRepository: UsuarioRepository
) : ViewModel() {
    private val _estado = MutableStateFlow(DetalleReservaUiState())
    val estado: StateFlow<DetalleReservaUiState> = _estado.asStateFlow()

    /** Mensajes de una sola vez para la pantalla. */
    private val _mensajes = Channel<String>(Channel.BUFFERED)
    val mensajes: Flow<String> = _mensajes.receiveAsFlow()

    /** Escucha la base, se cancela al abrir otra reserva */
    private var tareaEscucha: Job? = null

    // true mientras se espera la respuesta del servidor
    private var sincronizando = false

    /** Se llama al tocar una reserva de la lista, antes de navegar al detalle. */
    fun cargar(reservaId: Long, sesion: SesionUsuario) {
        tareaEscucha?.cancel()
        _estado.value = DetalleReservaUiState(cargando = true)
        val puedeVerTodas = sesion.tienePermiso(Permisos.RESERVA_VER_TODAS)

        sincronizando = true
        viewModelScope.launch {
            reservaRepository.sincronizarDetalle(reservaId)
            sincronizando = false
            _estado.update { if (it.detalle == null) it.copy(cargando = false) else it }
        }

        tareaEscucha = viewModelScope.launch {
            // Se actualiza sola si la reserva cambia de estado; cada cambio vuelve a pedir el pago al servidor
            reservaRepository.observarDetalle(reservaId)
                .collect { detalle ->
                    val visible = detalle?.takeIf {
                        puedeVerTodas || it.reserva.usuarioId == sesion.usuario.id
                    }
                    val gestionadaPor = visible?.reserva?.gestionadaPorId
                        ?.let { usuarioRepository.obtenerPorId(it) }
                        ?.let { "${it.nombre} ${it.apellido}" }

                    val reserva = visible?.reserva
                    val vigente = reserva?.estado == EstadoReserva.PENDIENTE ||
                            reserva?.estado == EstadoReserva.CONFIRMADA

                    _estado.value = DetalleReservaUiState(
                        detalle = visible,
                        resumen = _estado.value.resumen?.takeIf { it.reservaId == reservaId },
                        gestionadaPor = gestionadaPor,
                        // Recalcula con cada cambio, así el botón desaparece apenas se cancela
                        puedeCancelar = reserva != null && vigente && sesion.puedeCancelar(reserva),
                        cargando = visible == null && sincronizando
                    )

                    if (visible != null) {
                        val resumen = finanzasRepository.obtenerResumen(reservaId)
                        _estado.update {
                            it.copy(resumen = resumen ?: it.resumen, resumenNoDisponible = resumen == null)
                        }
                    }
                }
        }
    }

    /** Cancela la reserva que se está viendo. */
    fun cancelar(motivo: String?, sesion: SesionUsuario) {
        val reserva = _estado.value.detalle?.reserva ?: return
        if (!_estado.value.puedeCancelar) return
        viewModelScope.launch {
            val resultado = reservaRepository.cancelar(reserva.id, motivo)
            _mensajes.send(
                mensajeDe(resultado, exito = "Reserva cancelada", conflicto = "No se pudo cancelar: la reserva ya terminó")
            )
        }
    }
}
