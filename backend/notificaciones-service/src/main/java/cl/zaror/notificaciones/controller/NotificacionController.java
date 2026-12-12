package cl.zaror.notificaciones.controller;

import cl.zaror.notificaciones.dto.request.AvisoRequestDto;
import cl.zaror.notificaciones.dto.response.AvisoEnviadoDto;
import cl.zaror.notificaciones.dto.response.CantidadDto;
import cl.zaror.notificaciones.dto.response.NotificacionResponseDto;
import cl.zaror.notificaciones.security.Permisos;
import cl.zaror.notificaciones.security.RequierePermiso;
import cl.zaror.notificaciones.security.UsuarioActual;
import cl.zaror.notificaciones.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notificaciones")
@RequiredArgsConstructor
@Tag(name = "Notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    @GetMapping
    @Operation(summary = "Mis avisos", description = "Los más recientes primero, hasta 200")
    public List<NotificacionResponseDto> listar(@Parameter(hidden = true) UsuarioActual actual) {
        return notificacionService.listarMias(actual);
    }

    @GetMapping("/no-leidas/cantidad")
    @Operation(summary = "Cuántos avisos tengo sin leer")
    public CantidadDto cantidadNoLeidas(@Parameter(hidden = true) UsuarioActual actual) {
        return new CantidadDto(notificacionService.contarNoLeidas(actual));
    }

    @PutMapping("/{id}/leida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Marcar un aviso como leído", description = "404 si no existe o es de otra persona")
    public void marcarLeida(@PathVariable Long id, @Parameter(hidden = true) UsuarioActual actual) {
        notificacionService.marcarLeida(actual, id);
    }

    @PutMapping("/leidas")
    @Operation(summary = "Marcar todos mis avisos como leídos", description = "Devuelve cuántos cambiaron")
    public CantidadDto marcarTodasLeidas(@Parameter(hidden = true) UsuarioActual actual) {
        return new CantidadDto((long) notificacionService.marcarTodasLeidas(actual));
    }

    @PostMapping("/avisos")
    @RequierePermiso(Permisos.AVISO_ENVIAR)
    @Operation(summary = "Enviar un aviso general",
            description = "A TODOS, solo VECINOS o toda la DIRECTIVA, sin incluir a quien lo envía. 422 si no hay a quién enviarlo")
    public AvisoEnviadoDto enviarAviso(@Valid @RequestBody AvisoRequestDto dto,
                                       @Parameter(hidden = true) UsuarioActual actual) {
        return notificacionService.enviarAviso(actual, dto);
    }

}
