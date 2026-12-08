package cl.zaror.finanzas.controller;

import cl.zaror.finanzas.dto.request.DevolverPagosRequestDto;
import cl.zaror.finanzas.service.DevolucionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/pagos")
@RequiredArgsConstructor
@Tag(name = "Interno", description = "Solo servicio a servicio")
public class InternoPagoController {

    private final DevolucionService devolucionService;

    @PostMapping("/devolver")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Devolver los pagos de una reserva rechazada o cancelada",
            description = "Marca los pagos como devueltos y avisa al vecino y a Tesorería")
    public void devolver(@Valid @RequestBody DevolverPagosRequestDto dto) {
        devolucionService.devolverPagosDeReserva(dto);
    }

}
