package com.example.vecinoszaror.repository

import com.example.vecinoszaror.model.Permiso
import com.example.vecinoszaror.model.Rol
import com.example.vecinoszaror.model.RolConPermisos
import com.example.vecinoszaror.remote.PermisoDto
import com.example.vecinoszaror.remote.UsuariosApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.coroutines.cancellation.CancellationException

/** Roles, permisos y su relación. */
class RolPermisoRepository(
    private val api: UsuariosApi
) {
    private val _roles = MutableStateFlow<List<RolConPermisos>>(emptyList())
    private val _permisos = MutableStateFlow<List<Permiso>>(emptyList())

    fun observarRoles(): Flow<List<Rol>> = _roles.map { roles -> roles.map { it.rol } }

    fun observarRolesConPermisos(): Flow<List<RolConPermisos>> = _roles.asStateFlow()

    fun observarPermisos(): Flow<List<Permiso>> = _permisos.asStateFlow()


    suspend fun sincronizar(): Boolean = try {
        val respuestaRoles = api.roles()
        val respuestaPermisos = api.permisos()
        val roles = respuestaRoles.body()
        val permisos = respuestaPermisos.body()
        if (respuestaRoles.isSuccessful && respuestaPermisos.isSuccessful && roles != null && permisos != null) {
            _permisos.value = permisos.map { it.aPermiso() }
            _roles.value = roles.map { dto ->
                RolConPermisos(
                    rol = Rol(id = dto.id, nombre = dto.nombre, descripcion = dto.descripcion.orEmpty()),
                    permisos = dto.permisos.map { it.aPermiso() }
                )
            }
            true
        } else {
            false
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    suspend fun asignarPermiso(rolId: Long, permisoId: Long): Boolean {
        if (!llamar { api.asignarPermiso(rolId, permisoId).isSuccessful }) return false
        val permiso = _permisos.value.firstOrNull { it.id == permisoId } ?: return true
        _roles.update { roles ->
            roles.map { rol ->
                if (rol.rol.id == rolId && rol.permisos.none { it.id == permisoId }) {
                    rol.copy(permisos = rol.permisos + permiso)
                } else {
                    rol
                }
            }
        }
        return true
    }

    suspend fun quitarPermiso(rolId: Long, permisoId: Long): Boolean {
        if (!llamar { api.quitarPermiso(rolId, permisoId).isSuccessful }) return false
        _roles.update { roles ->
            roles.map { rol ->
                if (rol.rol.id == rolId) rol.copy(permisos = rol.permisos.filter { it.id != permisoId }) else rol
            }
        }
        return true
    }

    private suspend fun llamar(accion: suspend () -> Boolean): Boolean = try {
        accion()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    private fun PermisoDto.aPermiso() = Permiso(id = id, codigo = codigo, descripcion = descripcion, modulo = modulo)
}
