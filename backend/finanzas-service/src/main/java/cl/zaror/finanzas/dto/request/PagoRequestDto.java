package cl.zaror.finanzas.dto.request;

import cl.zaror.finanzas.model.MetodoPago;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "PagoRequest", description = "Pago de arriendo. El comprobante se sube aparte (PUT /api/pagos/{id}/comprobante)")
public class PagoRequestDto {

    @NotNull(message = "La reserva es obligatoria")
    private Long reservaId;

    @Schema(description = "Pesos chilenos. No puede superar lo que falta por pagar")
    @NotNull(message = "El monto es obligatorio")
    @Min(value = 1, message = "El monto debe ser mayor a 0")
    private Long monto;

    @Schema(description = "Opcional: si no viene, EFECTIVO")
    private MetodoPago metodo;

    @Size(max = 500, message = "La observación no puede superar los 500 caracteres")
    private String observacion;

}
