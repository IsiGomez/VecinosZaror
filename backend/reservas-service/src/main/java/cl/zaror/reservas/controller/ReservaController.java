package cl.zaror.reservas.controller;

import cl.zaror.reservas.dto.request.ReservaObservacionRequestDto;
import cl.zaror.reservas.dto.request.ReservaSolicitudRequestDto;
import cl.zaror.reservas.dto.response.ReservaResponseDto;
import cl.zaror.reservas.security.Permisos;
import cl.zaror.reservas.security.RequierePermiso;
import cl.zaror.reservas.security.UsuarioActual;
import cl.zaror.reservas.service.ReservaService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservas")
@RequiredArgsConstructor
@Tag(name = "Reservas")
public class ReservaController {

    private final ReservaService reservaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequierePermiso(Permisos.RESERVA_SOLICITAR)
    @Operation(summary = "Solicitar un arriendo",
            description = "El solicitante es quien hace la petición. 400 datos inválidos, 422 recinto no disponible o capacidad excedida, 409 horario ocupado")
    public ReservaResponseDto solicitar(@Valid @RequestBody ReservaSolicitudRequestDto dto,
                                        @Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.solicitar(actual, dto);
    }

    @GetMapping
    @RequierePermiso(Permisos.RESERVA_VER_TODAS)
    @Operation(summary = "Listar todas las reservas", description = "Las más recientes primero")
    public List<ReservaResponseDto> listarTodas() {
        return reservaService.listarTodas();
    }

    @GetMapping("/mias")
    @RequierePermiso(Permisos.RESERVA_VER_PROPIAS)
    @Operation(summary = "Listar mis reservas")
    public List<ReservaResponseDto> listarMias(@Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.listarDeUsuario(actual.id());
    }

    @GetMapping("/ocupacion")
    @RequierePermiso(Permisos.RESERVA_VERIFICAR_DISPONIBILIDAD)
    @Operation(summary = "Ocupación de un recinto en un rango",
            description = "Reservas PENDIENTE o CONFIRMADA que tocan [desde, hasta). Fechas en milisegundos (epoch)")
    public List<ReservaResponseDto> ocupacion(@RequestParam Long recintoId,
                                              @RequestParam Long desde,
                                              @RequestParam Long hasta) {
        return reservaService.ocupacion(recintoId, desde, hasta);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una reserva", description = "La ve su dueño o quien puede ver todas las reservas")
    public ReservaResponseDto obtener(@PathVariable Long id, @Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.obtener(actual, id);
    }

    @PutMapping("/{id}/confirmar")
    @RequierePermiso(Permisos.RESERVA_GESTIONAR)
    @Operation(summary = "Confirmar una reserva PENDIENTE", description = "409 si ya fue gestionada. Avisa al vecino")
    public ReservaResponseDto confirmar(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) ReservaObservacionRequestDto dto,
                                        @Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.confirmar(actual, id, observacionDe(dto));
    }

    @PutMapping("/{id}/rechazar")
    @RequierePermiso(Permisos.RESERVA_GESTIONAR)
    @Operation(summary = "Rechazar una reserva PENDIENTE",
            description = "409 si ya fue gestionada. Devuelve los pagos (si hay) y avisa al vecino")
    public ReservaResponseDto rechazar(@PathVariable Long id,
                                       @Valid @RequestBody(required = false) ReservaObservacionRequestDto dto,
                                       @Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.rechazar(actual, id, observacionDe(dto));
    }

    @PutMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar una reserva PENDIENTE o CONFIRMADA",
            description = "La cancela su dueño o quien gestiona reservas. Devuelve los pagos (si hay). Si cancela otra persona, avisa al vecino")
    public ReservaResponseDto cancelar(@PathVariable Long id,
                                       @Valid @RequestBody(required = false) ReservaObservacionRequestDto dto,
                                       @Parameter(hidden = true) UsuarioActual actual) {
        return reservaService.cancelar(actual, id, observacionDe(dto));
    }

    private static String observacionDe(ReservaObservacionRequestDto dto) {
        return dto == null ? null : dto.getObservacion();
    }

}
