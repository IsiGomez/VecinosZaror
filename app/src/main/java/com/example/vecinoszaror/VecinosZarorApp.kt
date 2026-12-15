package com.example.vecinoszaror

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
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
import com.example.vecinoszaror.util.LectorComprobanteAndroid

/** Se crean la base de datos y los repositories. */
class VecinosZarorApp : Application(), SingletonImageLoader.Factory {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val authRepository by lazy { AuthRepository(RetrofitInstance.authApi, database.usuarioDao()) }
    val rolPermisoRepository by lazy { RolPermisoRepository(RetrofitInstance.usuariosApi) }
    val usuarioRepository by lazy { UsuarioRepository(RetrofitInstance.usuariosApi, database.usuarioDao()) }
    val recintoRepository by lazy {
        RecintoRepository(database.recintoDao(), RetrofitInstance.recintosApi)
    }
    val reservaRepository by lazy { ReservaRepository(database, RetrofitInstance.reservasApi) }
    val finanzasRepository by lazy {
        FinanzasRepository(
            api = RetrofitInstance.finanzasApi,
            lector = LectorComprobanteAndroid(this),
            urlBase = RetrofitInstance.URL_BACKEND
        )
    }
    val notificacionRepository by lazy { NotificacionRepository(RetrofitInstance.notificacionesApi) }
    val indicadoresRepository by lazy { IndicadoresRepository(RetrofitInstance.indicadoresApi) }

    /** Coil baja los comprobantes de pagos y gastos desde el backend, que exige el token */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { RetrofitInstance.clienteConSesion })) }
            .build()
}
