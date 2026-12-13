package com.example.vecinoszaror.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {

    private const val URL_BACKEND = "http://192.168.100.22:8080/"

    private fun crear(baseUrl: String, conSesion: Boolean): Retrofit {
        val cliente = OkHttpClient.Builder()
            .apply { if (conSesion) addInterceptor(AutenticacionInterceptor()) }
            .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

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
}