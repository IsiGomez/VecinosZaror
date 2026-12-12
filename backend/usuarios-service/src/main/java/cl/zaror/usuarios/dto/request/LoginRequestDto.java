package cl.zaror.usuarios.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "LoginRequest", description = "Credenciales para iniciar sesión")
public class LoginRequestDto {

    @Schema(example = "directiva@zaror.test")
    @NotBlank(message = "El correo es obligatorio")
    private String email;

    @Schema(example = "demo1234")
    @NotBlank(message = "La clave es obligatoria")
    private String clave;

}
