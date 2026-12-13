package com.example.vecinoszaror.remote

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import retrofit2.Response

fun Response<*>.mensajeDelServidor(): String? {
    val texto = try {
        errorBody()?.string()
    } catch (e: Exception) {
        null
    }
    if (texto.isNullOrBlank()) return null

    return try {
        val elemento = JsonParser.parseString(texto)
        val objeto: JsonObject? = when {
            elemento.isJsonObject -> elemento.asJsonObject
            elemento.isJsonArray -> (elemento as JsonArray).firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
            else -> null
        }
        objeto?.get("mensaje")?.takeIf { it.isJsonPrimitive }?.asString
    } catch (e: Exception) {
        null
    }
}
