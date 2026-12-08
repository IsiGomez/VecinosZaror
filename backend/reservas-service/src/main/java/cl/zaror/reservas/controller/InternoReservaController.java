package cl.zaror.reservas.controller;

import cl.zaror.reservas.dto.response.ReservaInternaDto;
import cl.zaror.reservas.service.ReservaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/reservas")
@RequiredArgsConstructor
@Tag(name = "Interno", description = "Solo servicio a servicio")
public class InternoReservaController {

    private final ReservaService reservaService;

    @GetMapping
    @Operation(summary = "Datos mínimos de varias reservas (para finanzas-service)",
            description = "Los ids inexistentes se omiten")
    public List<ReservaInternaDto> obtenerVarias(@RequestParam(required = false) List<Long> ids) {
        return reservaService.obtenerInternas(ids);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Datos mínimos de una reserva (para finanzas-service)")
    public ReservaInternaDto obtener(@PathVariable Long id) {
        return reservaService.obtenerInterna(id);
    }

}
