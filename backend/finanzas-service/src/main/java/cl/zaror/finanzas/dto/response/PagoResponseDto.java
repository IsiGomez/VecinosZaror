package cl.zaror.finanzas.dto.response;

import cl.zaror.finanzas.model.MetodoPago;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "PagoResponse")
public class PagoResponseDto {

    private Long id;

    private Long reservaId;

    private Long monto;

    private MetodoPago metodo;

    private Long fechaPago;

    private String observacion;

    private Long registradoPorId;

    private Boolean devuelto;

    private Long fechaDevolucion;

    @Schema(description = "Si es true, el archivo se descarga en GET /api/pagos/{id}/comprobante")
    private Boolean tieneComprobante;

}
