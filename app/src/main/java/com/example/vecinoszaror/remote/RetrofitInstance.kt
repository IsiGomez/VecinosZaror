package com.example.vecinoszaror.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {

    const val URL_BACKEND = "http://192.168.100.22:8080/"

    private fun cliente(conSesion: Boolean, segundos: Long = 15): OkHttpClient =
        OkHttpClient.Builder()
            .apply { if (conSesion) addInterceptor(AutenticacionInterceptor()) }
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(segundos, TimeUnit.SECONDS)
            .writeTimeout(segundos, TimeUnit.SECONDS)
            .build()

    private fun crear(baseUrl: String, cliente: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    private fun crear(baseUrl: String, conSesion: Boolean): Retrofit = crear(baseUrl, cliente(conSesion))

    /** Cliente con el token de la sesión. Lo usa Coil para bajar los comprobantes */
    val clienteConSesion: OkHttpClient by lazy { cliente(conSesion = true, segundos = 30) }

    val indicadoresApi: IndicadoresApi by lazy {
        crear("https://cl.dolarapi.com/", conSesion = false).create(IndicadoresApi::class.java)
    }

    val authApi: AuthApi by lazy {
        crear(URL_BACKEND, conSesion = true).create(AuthApi::class.java)
    }

    val usuariosApi: UsuariosApi by lazy {
        crear(URL_BACKEND, conSesion = true).create(UsuariosApi::class.java)
    }

    val recintosApi: RecintosApi by lazy {
        crear(URL_BACKEND, conSesion = true).create(RecintosApi::class.java)
    }

    val reservasApi: ReservasApi by lazy {
        crear(URL_BACKEND, conSesion = true).create(ReservasApi::class.java)
    }

    val notificacionesApi: NotificacionesApi by lazy {
        crear(URL_BACKEND, conSesion = true).create(NotificacionesApi::class.java)
    }

    val finanzasApi: FinanzasApi by lazy {
        crear(URL_BACKEND, cliente(conSesion = true, segundos = 60)).create(FinanzasApi::class.java)
    }
}