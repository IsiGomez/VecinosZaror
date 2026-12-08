package cl.zaror.finanzas.dto.response;

import cl.zaror.finanzas.model.CategoriaGasto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "GastoResponse")
public class GastoResponseDto {

    private Long id;

    private CategoriaGasto categoria;

    private String descripcion;

    private Long monto;

    private Long fechaGasto;

    private Long registradoPorId;

    @Schema(description = "Si es true, el archivo se descarga en GET /api/gastos/{id}/comprobante")
    private Boolean tieneComprobante;

}
