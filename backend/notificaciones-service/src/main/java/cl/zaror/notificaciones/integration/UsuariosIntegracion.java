package cl.zaror.notificaciones.integration;

import cl.zaror.notificaciones.client.UsuariosClient;
import cl.zaror.notificaciones.dto.remote.UsuarioContactoRemotoDto;
import cl.zaror.notificaciones.exception.ApiException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UsuariosIntegracion {

    private final UsuariosClient usuariosClient;

    public List<Long> idsPorRoles(List<String> roles) {
        try {
            List<Long> ids = usuariosClient.idsConRoles(roles);
            return ids == null ? List.of() : ids;
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudo consultar a los destinatarios. Intenta nuevamente");
        }
    }

    public List<Long> idsConPermiso(String permiso) {
        try {
            List<Long> ids = usuariosClient.idsConPermiso(permiso);
            return ids == null ? List.of() : ids;
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudo consultar a los destinatarios. Intenta nuevamente");
        }
    }

    public Optional<UsuarioContactoRemotoDto> buscarPorEmail(String email) {
        try {
            return Optional.ofNullable(usuariosClient.buscarPorEmail(email));
        } catch (FeignException.NotFound e) {
            return Optional.empty();
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudo consultar el usuario. Intenta nuevamente");
        }
    }

}
