package cl.zaror.finanzas.dto.request;

import cl.zaror.finanzas.model.CategoriaGasto;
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
@Schema(name = "GastoRequest", description = "Gasto de la Junta. La boleta se sube aparte (PUT /api/gastos/{id}/comprobante)")
public class GastoRequestDto {

    @NotNull(message = "La categoría es obligatoria")
    private CategoriaGasto categoria;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
    private String descripcion;

    @NotNull(message = "El monto es obligatorio")
    @Min(value = 1, message = "El monto debe ser mayor a 0")
    private Long monto;

}
