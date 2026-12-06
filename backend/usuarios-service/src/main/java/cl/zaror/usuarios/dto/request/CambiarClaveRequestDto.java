package cl.zaror.usuarios.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "CambiarClaveRequest", description = "Cambio de clave del propio usuario")
public class CambiarClaveRequestDto {

    @NotBlank(message = "La clave actual es obligatoria")
    private String claveActual;

    @NotBlank(message = "La clave nueva es obligatoria")
    @Size(min = 6, max = 72, message = "La clave nueva debe tener entre 6 y 72 caracteres")
    private String claveNueva;

}
