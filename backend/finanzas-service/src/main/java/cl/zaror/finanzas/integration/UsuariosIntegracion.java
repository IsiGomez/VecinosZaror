package cl.zaror.finanzas.integration;

import cl.zaror.finanzas.client.UsuariosClient;
import cl.zaror.finanzas.dto.remote.UsuarioResumenRemotoDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class UsuariosIntegracion {

    private static final String NOMBRE_POR_DEFECTO = "el vecino";

    private final UsuariosClient usuariosClient;

    public List<Long> idsConPermiso(String permiso) {
        try {
            List<Long> ids = usuariosClient.idsConPermiso(permiso);
            return ids == null ? List.of() : ids;
        } catch (Exception e) {
            log.warn("No se pudieron consultar los usuarios con permiso {}: {}", permiso, e.getMessage());
            return List.of();
        }
    }

    public String nombreCompleto(Long usuarioId) {
        try {
            UsuarioResumenRemotoDto usuario = usuariosClient.resumen(usuarioId);
            if (usuario == null) {
                return NOMBRE_POR_DEFECTO;
            }
            String nombre = (usuario.getNombre() + " " + usuario.getApellido()).trim();
            return nombre.isEmpty() ? NOMBRE_POR_DEFECTO : nombre;
        } catch (Exception e) {
            log.warn("No se pudo consultar el usuario {}: {}", usuarioId, e.getMessage());
            return NOMBRE_POR_DEFECTO;
        }
    }

}
