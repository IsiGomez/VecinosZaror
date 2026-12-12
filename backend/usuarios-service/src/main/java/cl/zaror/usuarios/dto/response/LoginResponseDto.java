package cl.zaror.usuarios.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "LoginResponse", description = "Token JWT y datos de la sesión")
public class LoginResponseDto {

    @Schema(description = "Se envía en el header Authorization: Bearer <token>")
    private String token;

    private String tipo;

    @Schema(description = "Duración del token en milisegundos")
    private Long expiraEn;

    private UsuarioResponseDto usuario;

    @Schema(description = "Códigos de permiso del rol del usuario")
    private List<String> permisos;

}
