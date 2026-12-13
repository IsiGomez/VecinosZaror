package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.uistate.OlvidoClaveUiState
import com.example.vecinoszaror.repository.ResultadoSolicitudClave
import com.example.vecinoszaror.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Pide al servidor que avise a quienes administran usuarios para que le asignen una clave nueva. */
class OlvidoClaveViewModel(
    private val usuarioRepository: UsuarioRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(OlvidoClaveUiState())
    val estado: StateFlow<OlvidoClaveUiState> = _estado.asStateFlow()

    fun onEmailChange(valor: String) {
        _estado.update { it.copy(email = valor, errorEmail = null) }
    }

    fun reiniciar() {
        _estado.value = OlvidoClaveUiState()
    }

    fun solicitar() {
        if (_estado.value.enviando) return
        val email = _estado.value.email.trim()

        val error = when {
            email.isEmpty() -> "Ingresa tu correo"
            !EMAIL_REGEX.matches(email) -> "El correo no es válido"
            else -> null
        }
        if (error != null) {
            _estado.update { it.copy(errorEmail = error) }
            return
        }

        _estado.update { it.copy(enviando = true) }
        viewModelScope.launch {
            when (usuarioRepository.solicitarNuevaClave(email)) {
                ResultadoSolicitudClave.Enviada ->
                    _estado.update { it.copy(enviando = false, enviado = true) }
                ResultadoSolicitudClave.SinConexion -> _estado.update {
                    it.copy(enviando = false, errorEmail = "Sin conexión con el servidor. Inténtalo de nuevo.")
                }
                ResultadoSolicitudClave.ErrorServidor -> _estado.update {
                    it.copy(enviando = false, errorEmail = "No se pudo enviar la solicitud. Inténtalo de nuevo.")
                }
            }
        }
    }

    private companion object {
        val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
