package cl.zaror.finanzas.controller;

import cl.zaror.finanzas.dto.request.PagoRequestDto;
import cl.zaror.finanzas.dto.response.PagoResponseDto;
import cl.zaror.finanzas.dto.response.ResumenPagoReservaDto;
import cl.zaror.finanzas.dto.response.TotalDto;
import cl.zaror.finanzas.security.Permisos;
import cl.zaror.finanzas.security.RequierePermiso;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.PagoService;
import cl.zaror.finanzas.service.ResumenPagoService;
import cl.zaror.finanzas.storage.ComprobanteDescarga;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
@Tag(name = "Pagos")
public class PagoController {

    private final PagoService pagoService;

    private final ResumenPagoService resumenPagoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequierePermiso(Permisos.PAGO_REGISTRAR)
    @Operation(summary = "Registrar un pago de arriendo",
            description = "404 si la reserva no existe, 422 si no está vigente o el monto supera lo que falta por pagar. Avisa al vecino")
    public PagoResponseDto registrar(@Valid @RequestBody PagoRequestDto dto,
                                     @Parameter(hidden = true) UsuarioActual actual) {
        return pagoService.registrar(actual, dto);
    }

    @GetMapping
    @RequierePermiso(Permisos.FINANZAS_VER_DETALLE)
    @Operation(summary = "Listar todos los pagos", description = "Los más recientes primero")
    public List<PagoResponseDto> listar() {
        return pagoService.listar();
    }

    @GetMapping("/total")
    @RequierePermiso(Permisos.FINANZAS_VER_DETALLE)
    @Operation(summary = "Total de ingresos", description = "Suma de los pagos vigentes (no devueltos)")
    public TotalDto total() {
        return new TotalDto(pagoService.totalIngresos());
    }

    @GetMapping("/reserva/{reservaId}")
    @Operation(summary = "Pagos de una reserva", description = "Los ve el dueño de la reserva o el personal")
    public List<PagoResponseDto> deReserva(@PathVariable Long reservaId,
                                           @Parameter(hidden = true) UsuarioActual actual) {
        return pagoService.listarDeReserva(actual, reservaId);
    }

    @GetMapping("/reserva/{reservaId}/resumen")
    @Operation(summary = "Cómo va el pago de una reserva",
            description = "Pagado, devuelto, pendiente y estado (NO_APLICA, SIN_COSTO, PENDIENTE, ABONADO, PAGADO)")
    public ResumenPagoReservaDto resumen(@PathVariable Long reservaId,
                                         @Parameter(hidden = true) UsuarioActual actual) {
        return resumenPagoService.resumen(actual, reservaId);
    }

    @GetMapping("/resumenes")
    @Operation(summary = "Resumen de pago de varias reservas",
            description = "Repetir reservaIds=1&reservaIds=2. Se omiten las que quien consulta no puede ver")
    public List<ResumenPagoReservaDto> resumenes(@RequestParam(required = false) List<Long> reservaIds,
                                                 @Parameter(hidden = true) UsuarioActual actual) {
        return resumenPagoService.resumenes(actual, reservaIds);
    }

    @PutMapping(value = "/{id}/comprobante", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequierePermiso(Permisos.PAGO_REGISTRAR)
    @Operation(summary = "Subir (o reemplazar) el comprobante de un pago",
            description = "multipart/form-data con el campo 'archivo'. JPG, PNG, WEBP o PDF, hasta 5 MB")
    public PagoResponseDto subirComprobante(@PathVariable Long id, @RequestParam("archivo") MultipartFile archivo) {
        return pagoService.adjuntarComprobante(id, archivo);
    }

    @GetMapping("/{id}/comprobante")
    @RequierePermiso(Permisos.FINANZAS_VER_DETALLE)
    @Operation(summary = "Descargar el comprobante de un pago")
    public ResponseEntity<org.springframework.core.io.Resource> comprobante(@PathVariable Long id) {
        ComprobanteDescarga descarga = pagoService.obtenerComprobante(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(descarga.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .body(descarga.recurso());
    }

}
