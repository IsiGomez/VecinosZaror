package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vecinoszaror.model.SesionUsuario
import com.example.vecinoszaror.model.Usuario
import com.example.vecinoszaror.model.uistate.LoginErrores
import com.example.vecinoszaror.model.uistate.LoginUiState
import com.example.vecinoszaror.repository.AuthRepository
import com.example.vecinoszaror.repository.ResultadoLogin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Maneja el formulario de login y la sesión del usuario (quién es y qué puede hacer). */
class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    private val _sesion = MutableStateFlow<SesionUsuario?>(null)
    val sesion: StateFlow<SesionUsuario?> = _sesion.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sesionExpirada.collect { alExpirarSesion() }
        }
    }

    /** Al escribir en un campo se actualiza su valor y se limpian sus errores */
    fun onEmailChange(valor: String) {
        _estado.update { it.copy(email = valor, errores = it.errores.copy(email = null, general = null)) }
    }

    fun onClaveChange(valor: String) {
        _estado.update { it.copy(clave = valor, errores = it.errores.copy(clave = null, general = null)) }
    }

    fun iniciarSesion() {
        if (_estado.value.cargando || !validarFormulario()) return
        _estado.update { it.copy(cargando = true) }

        viewModelScope.launch {
            val datos = _estado.value
            when (val resultado = authRepository.iniciarSesion(datos.email, datos.clave)) {
                is ResultadoLogin.Exito -> {
                    _sesion.value = resultado.sesion
                    _estado.value = LoginUiState() // limpia el formulario
                }
                ResultadoLogin.CredencialesInvalidas -> mostrarErrorGeneral("Correo o clave incorrectos")
                ResultadoLogin.SinConexion -> mostrarErrorGeneral(
                    "No se pudo conectar con el servidor. Revisa que estés en el mismo Wi-Fi que el computador"
                )
                ResultadoLogin.ErrorServidor -> mostrarErrorGeneral(
                    "El servidor no respondió como se esperaba. Inténtalo de nuevo"
                )
            }
        }
    }

    /** Cambia los datos del usuario en la sesión (nombre / teléfono) sin cerrarla. */
    fun actualizarUsuario(usuario: Usuario) {
        _sesion.update { it?.copy(usuario = usuario) }
    }

    fun cerrarSesion() {
        authRepository.cerrarSesion()
        _sesion.value = null
        _estado.value = LoginUiState()
    }

    private fun alExpirarSesion() {
        _sesion.value = null
        _estado.value = LoginUiState(
            errores = LoginErrores(general = "Tu sesión expiró. Inicia sesión nuevamente")
        )
    }

    /** Valida los campos, si hay errores los deja en el estado y devuelve false. */
    private fun validarFormulario(): Boolean {
        val datos = _estado.value
        val errorEmail = when {
            datos.email.isBlank() -> "Ingresa tu correo"
            !EMAIL_REGEX.matches(datos.email.trim()) -> "El correo no es válido"
            else -> null
        }
        val errorClave = when {
            datos.clave.isBlank() -> "Ingresa tu clave"
            datos.clave.length < CLAVE_MINIMA -> "La clave debe tener al menos $CLAVE_MINIMA caracteres"
            else -> null
        }
        _estado.update { it.copy(errores = it.errores.copy(email = errorEmail, clave = errorClave)) }
        return errorEmail == null && errorClave == null
    }

    private fun mostrarErrorGeneral(mensaje: String) {
        _estado.update { it.copy(cargando = false, errores = it.errores.copy(general = mensaje)) }
    }

    private companion object {
        const val CLAVE_MINIMA = 6
        val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
