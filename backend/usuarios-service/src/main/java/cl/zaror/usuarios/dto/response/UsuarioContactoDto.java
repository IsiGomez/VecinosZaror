package cl.zaror.usuarios.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "UsuarioContacto", description = "Datos para avisar sobre un usuario (solo uso interno entre servicios)")
public class UsuarioContactoDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String email;

    private Boolean activo;

}
