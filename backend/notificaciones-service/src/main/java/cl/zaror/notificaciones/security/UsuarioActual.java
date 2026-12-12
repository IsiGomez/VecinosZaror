package cl.zaror.notificaciones.security;

import java.util.Set;

/** Quién hace la petición. El gateway lo informa por headers después de validar el JWT. */
public record UsuarioActual(Long id, String email, String rol, Set<String> permisos) {

    public boolean tienePermiso(String codigo) {
        return permisos.contains(codigo);
    }

    public boolean esElMismo(Long usuarioId) {
        return id != null && id.equals(usuarioId);
    }

}
