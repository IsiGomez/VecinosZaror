package com.example.vecinoszaror.repository

import android.database.sqlite.SQLiteConstraintException
import com.example.vecinoszaror.database.dao.UsuarioDao
import com.example.vecinoszaror.model.Usuario


suspend fun UsuarioDao.reflejar(usuario: Usuario) {
    try {
        val existente = obtenerPorId(usuario.id)
        if (existente == null) {
            insertar(usuario)
        } else {
            actualizar(usuario.copy(claveHash = existente.claveHash))
        }
    } catch (e: SQLiteConstraintException) {
    }
}
