package cl.zaror.finanzas.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "InformeResponse")
public class InformeResponseDto {

    private Long id;

    private String titulo;

    private Long periodoInicio;

    private Long periodoFin;

    private Long totalIngresos;

    private Long totalGastos;

    @Schema(description = "totalIngresos - totalGastos")
    private Long saldo;

    private String observaciones;

    private Long generadoPorId;

    private Long fechaGeneracion;

    private Boolean publicado;

}
