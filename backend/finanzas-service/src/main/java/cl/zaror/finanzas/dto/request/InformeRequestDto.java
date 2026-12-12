package cl.zaror.finanzas.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "InformeRequest", description = "Informe de cuentas. Los totales los calcula el servidor")
public class InformeRequestDto {

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 150, message = "El título no puede superar los 150 caracteres")
    private String titulo;

    @Schema(description = "Inicio del período en milisegundos (epoch)")
    @NotNull(message = "El inicio del período es obligatorio")
    private Long periodoInicio;

    @Schema(description = "Término del período en milisegundos (epoch)")
    @NotNull(message = "El término del período es obligatorio")
    private Long periodoFin;

    @Size(max = 500, message = "Las observaciones no pueden superar los 500 caracteres")
    private String observaciones;

}
