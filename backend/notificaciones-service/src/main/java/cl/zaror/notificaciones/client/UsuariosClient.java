package cl.zaror.notificaciones.client;

import cl.zaror.notificaciones.dto.remote.UsuarioContactoRemotoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "usuarios-service")
public interface UsuariosClient {

    @GetMapping("/internal/usuarios/ids")
    List<Long> idsConRoles(@RequestParam("rol") List<String> roles);

    @GetMapping("/internal/usuarios/ids")
    List<Long> idsConPermiso(@RequestParam("permiso") String permiso);

    @GetMapping("/internal/usuarios/por-email")
    UsuarioContactoRemotoDto buscarPorEmail(@RequestParam("email") String email);

}
