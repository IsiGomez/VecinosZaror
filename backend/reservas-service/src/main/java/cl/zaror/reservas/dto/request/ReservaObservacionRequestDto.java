package cl.zaror.reservas.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "ReservaObservacionRequest", description = "Observación opcional al confirmar, rechazar o cancelar (se le muestra al vecino)")
public class ReservaObservacionRequestDto {

    @Size(max = 500, message = "La observación no puede superar los 500 caracteres")
    private String observacion;

}
