package cl.zaror.notificaciones.controller;

import cl.zaror.notificaciones.dto.request.NotificacionInternaRequestDto;
import cl.zaror.notificaciones.service.NotificacionService;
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
@RequestMapping("/internal/notificaciones")
@RequiredArgsConstructor
@Tag(name = "Interno", description = "Solo servicio a servicio")
public class InternoNotificacionController {

    private final NotificacionService notificacionService;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Crear un aviso para uno o varios usuarios",
            description = "Lo usan reservas-service y finanzas-service")
    public void crear(@Valid @RequestBody NotificacionInternaRequestDto dto) {
        notificacionService.crear(dto);
    }

}
