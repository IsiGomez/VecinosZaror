package com.example.vecinoszaror.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.vecinoszaror.VecinosZarorApp

/**
 * Crea los ViewModels que necesitan los repositorios, tomandolos desde [VecinosZarorApp].
 * Cada ViewModel nuevo se agrega como un caso más del `when`.
 */
class ViewModelFactory(private val app: VecinosZarorApp) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(AuthViewModel::class.java) ->
            AuthViewModel(app.usuarioRepository, app.rolPermisoRepository) as T

        modelClass.isAssignableFrom(NavigationViewModel::class.java) ->
            NavigationViewModel() as T

        modelClass.isAssignableFrom(ReservasViewModel::class.java) ->
            ReservasViewModel(app.reservaRepository) as T

        modelClass.isAssignableFrom(SolicitudReservaViewModel::class.java) ->
            SolicitudReservaViewModel(app.reservaRepository, app.recintoRepository) as T

        modelClass.isAssignableFrom(DisponibilidadViewModel::class.java) ->
            DisponibilidadViewModel(app.reservaRepository, app.recintoRepository) as T

        modelClass.isAssignableFrom(FinanzasViewModel::class.java) ->
            FinanzasViewModel(app.finanzasRepository, app.reservaRepository) as T

        modelClass.isAssignableFrom(PagoViewModel::class.java) ->
            PagoViewModel(app.reservaRepository, app.finanzasRepository) as T

        modelClass.isAssignableFrom(GastoViewModel::class.java) ->
            GastoViewModel(app.finanzasRepository) as T

        modelClass.isAssignableFrom(AvisosViewModel::class.java) ->
            AvisosViewModel(app.notificacionRepository) as T

        modelClass.isAssignableFrom(EditarPerfilViewModel::class.java) ->
            EditarPerfilViewModel(app.usuarioRepository) as T

        modelClass.isAssignableFrom(OlvidoClaveViewModel::class.java) ->
            OlvidoClaveViewModel(app.usuarioRepository, app.notificacionRepository) as T

        modelClass.isAssignableFrom(CambiarClaveViewModel::class.java) ->
            CambiarClaveViewModel(app.usuarioRepository) as T

        modelClass.isAssignableFrom(EnviarAvisoViewModel::class.java) ->
            EnviarAvisoViewModel(app.usuarioRepository, app.notificacionRepository) as T

        modelClass.isAssignableFrom(DetalleReservaViewModel::class.java) ->
            DetalleReservaViewModel(app.reservaRepository, app.finanzasRepository, app.usuarioRepository) as T

        modelClass.isAssignableFrom(InformesViewModel::class.java) ->
            InformesViewModel(app.finanzasRepository) as T

        modelClass.isAssignableFrom(GenerarInformeViewModel::class.java) ->
            GenerarInformeViewModel(app.finanzasRepository) as T

        modelClass.isAssignableFrom(UsuariosViewModel::class.java) ->
            UsuariosViewModel(app.usuarioRepository, app.rolPermisoRepository) as T

        modelClass.isAssignableFrom(UsuarioFormularioViewModel::class.java) ->
            UsuarioFormularioViewModel(app.usuarioRepository, app.rolPermisoRepository) as T

        modelClass.isAssignableFrom(RecintosViewModel::class.java) ->
            RecintosViewModel(app.recintoRepository) as T

        modelClass.isAssignableFrom(RecintoFormularioViewModel::class.java) ->
            RecintoFormularioViewModel(app.recintoRepository) as T

        modelClass.isAssignableFrom(RolesViewModel::class.java) ->
            RolesViewModel(app.rolPermisoRepository) as T

        modelClass.isAssignableFrom(IndicadoresViewModel::class.java) ->
            IndicadoresViewModel(app.indicadoresRepository) as T

        else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}