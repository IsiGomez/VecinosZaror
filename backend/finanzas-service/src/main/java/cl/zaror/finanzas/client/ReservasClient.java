package cl.zaror.finanzas.client;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "reservas-service")
public interface ReservasClient {

    @GetMapping("/internal/reservas/{id}")
    ReservaRemotaDto obtener(@PathVariable("id") Long id);

    @GetMapping("/internal/reservas")
    List<ReservaRemotaDto> obtenerVarias(@RequestParam("ids") List<Long> ids);

}
