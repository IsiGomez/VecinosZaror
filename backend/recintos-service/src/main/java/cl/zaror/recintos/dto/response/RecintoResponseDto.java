package cl.zaror.recintos.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "RecintoResponse")
public class RecintoResponseDto {

    private Long id;

    private String nombre;

    private String descripcion;

    private Integer capacidadPersonas;

    @Schema(description = "Tarifa de arriendo en pesos chilenos")
    private Long tarifaBase;

    private Boolean activo;

}
