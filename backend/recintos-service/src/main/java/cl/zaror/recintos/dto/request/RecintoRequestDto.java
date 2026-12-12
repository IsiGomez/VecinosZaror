package cl.zaror.recintos.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "RecintoRequest", description = "Datos para crear o editar un recinto")
public class RecintoRequestDto {

    @Schema(description = "La app lo envía al editar, pero se ignora: el id va en la URL", hidden = true)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @Size(max = 500, message = "La descripción no puede superar los 500 caracteres")
    private String descripcion;

    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad debe ser mayor a 0")
    private Integer capacidadPersonas;

    @NotNull(message = "La tarifa es obligatoria")
    @Min(value = 0, message = "La tarifa no puede ser negativa")
    private Long tarifaBase;

    @Schema(description = "Opcional: al crear es true; al editar, si no viene se mantiene el valor actual")
    private Boolean activo;

}
