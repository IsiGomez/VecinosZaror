package com.example.vecinoszaror.remote

import okhttp3.Interceptor
import okhttp3.Response

/** Agrega el token a cada petición al backend y detecta cuando ya no sirve. */
class AutenticacionInterceptor : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = SesionToken.obtener()
        val pedido = if (token != null) {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        } else {
            chain.request()
        }

        val respuesta = chain.proceed(pedido)

        if (respuesta.code == 401 && token != null) {
            SesionToken.limpiar()
            SesionToken.avisarSesionExpirada()
        }
        return respuesta
    }
}
