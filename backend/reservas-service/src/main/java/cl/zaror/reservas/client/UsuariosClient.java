package cl.zaror.reservas.client;

import cl.zaror.reservas.dto.remote.UsuarioResumenRemotoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "usuarios-service")
public interface UsuariosClient {

    @GetMapping("/api/usuarios/resumenes")
    List<UsuarioResumenRemotoDto> resumenes(@RequestParam("ids") List<Long> ids);

}
