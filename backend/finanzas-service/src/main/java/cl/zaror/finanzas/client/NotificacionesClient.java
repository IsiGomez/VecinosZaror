package cl.zaror.finanzas.client;

import cl.zaror.finanzas.dto.remote.NotificacionRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notificaciones-service")
public interface NotificacionesClient {

    @PostMapping("/internal/notificaciones")
    void enviar(@RequestBody NotificacionRequestDto request);

}
