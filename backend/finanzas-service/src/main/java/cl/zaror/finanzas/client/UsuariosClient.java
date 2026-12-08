package cl.zaror.finanzas.client;

import cl.zaror.finanzas.dto.remote.UsuarioResumenRemotoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "usuarios-service")
public interface UsuariosClient {

    @GetMapping("/internal/usuarios/ids")
    List<Long> idsConPermiso(@RequestParam("permiso") String permiso);

    @GetMapping("/internal/usuarios/{id}/resumen")
    UsuarioResumenRemotoDto resumen(@PathVariable("id") Long id);

}
