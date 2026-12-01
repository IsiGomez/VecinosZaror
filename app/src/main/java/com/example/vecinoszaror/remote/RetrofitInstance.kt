package com.example.vecinoszaror.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitInstance {

    private fun crear(baseUrl: String): Retrofit {
        val cliente = OkHttpClient.Builder()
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
        crear("https://cl.dolarapi.com/").create(IndicadoresApi::class.java)
    }

    private const val URL_RECINTOS = "http://192.168.100.50:8080/"
    val recintosApi: RecintosApi by lazy {
        crear(URL_RECINTOS).create(RecintosApi::class.java)
    }
}