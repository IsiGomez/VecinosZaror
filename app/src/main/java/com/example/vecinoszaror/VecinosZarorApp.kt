package com.example.vecinoszaror

import android.app.Application
import com.example.vecinoszaror.database.AppDatabase
import com.example.vecinoszaror.repository.AuthRepository
import com.example.vecinoszaror.repository.FinanzasRepository
import com.example.vecinoszaror.repository.NotificacionRepository
import com.example.vecinoszaror.repository.RecintoRepository
import com.example.vecinoszaror.repository.ReservaRepository
import com.example.vecinoszaror.repository.RolPermisoRepository
import com.example.vecinoszaror.repository.UsuarioRepository
import com.example.vecinoszaror.remote.RetrofitInstance
import com.example.vecinoszaror.repository.IndicadoresRepository

/** Se crean la base de datos y los repositories. */
class VecinosZarorApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val authRepository by lazy { AuthRepository(RetrofitInstance.authApi, database.usuarioDao()) }
    val rolPermisoRepository by lazy { RolPermisoRepository(RetrofitInstance.usuariosApi) }
    val usuarioRepository by lazy { UsuarioRepository(RetrofitInstance.usuariosApi, database.usuarioDao()) }
    val recintoRepository by lazy {
        RecintoRepository(database.recintoDao(), RetrofitInstance.recintosApi)
    }
    val reservaRepository by lazy { ReservaRepository(database) }
    val finanzasRepository by lazy { FinanzasRepository(database) }
    val notificacionRepository by lazy { NotificacionRepository(database.notificacionDao()) }
    val indicadoresRepository by lazy { IndicadoresRepository(RetrofitInstance.indicadoresApi) }
}
