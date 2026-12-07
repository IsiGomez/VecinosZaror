package cl.zaror.reservas.client;

import cl.zaror.reservas.dto.remote.RecintoRemotoDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "recintos-service")
public interface RecintosClient {

    @GetMapping("/api/recintos/{id}")
    RecintoRemotoDto obtener(@PathVariable("id") Long id);

    @GetMapping("/api/recintos")
    List<RecintoRemotoDto> listar();

}
