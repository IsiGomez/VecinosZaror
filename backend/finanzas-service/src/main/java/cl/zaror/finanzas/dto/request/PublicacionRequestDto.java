package cl.zaror.finanzas.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "PublicacionRequest", description = "true publica el informe para los vecinos; false lo deja como borrador")
public class PublicacionRequestDto {

    @NotNull(message = "Debes indicar si el informe queda publicado")
    private Boolean publicado;

}
