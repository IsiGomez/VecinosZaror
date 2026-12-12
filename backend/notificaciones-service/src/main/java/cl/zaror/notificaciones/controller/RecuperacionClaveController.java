package cl.zaror.notificaciones.controller;

import cl.zaror.notificaciones.dto.request.OlvidoClaveRequestDto;
import cl.zaror.notificaciones.dto.response.MensajeDto;
import cl.zaror.notificaciones.service.RecuperacionClaveService;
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
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Recuperación de clave", description = "Ruta pública (no exige token)")
public class RecuperacionClaveController {

    static final String RESPUESTA = "Si el correo está registrado, se avisó a quienes administran usuarios para que te asignen una clave nueva.";

    private final RecuperacionClaveService recuperacionClaveService;

    @PostMapping("/olvido-clave")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Pedir una clave nueva",
            description = "Avisa a quienes administran usuarios. Responde siempre lo mismo, exista o no el correo")
    public MensajeDto olvidoClave(@Valid @RequestBody OlvidoClaveRequestDto dto) {
        recuperacionClaveService.solicitar(dto.getEmail());
        return new MensajeDto(RESPUESTA);
    }

}
