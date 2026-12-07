package cl.zaror.reservas.client;

import cl.zaror.reservas.dto.remote.DevolverPagosRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "finanzas-service")
public interface FinanzasClient {

    @PostMapping("/internal/pagos/devolver")
    void devolverPagos(@RequestBody DevolverPagosRequestDto request);

}
