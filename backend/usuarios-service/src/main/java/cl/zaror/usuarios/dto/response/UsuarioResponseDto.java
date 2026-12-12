package cl.zaror.usuarios.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "UsuarioResponse", description = "Datos de un usuario (nunca incluye la clave)")
public class UsuarioResponseDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String email;

    private String telefono;

    private Long rolId;

    private String rolNombre;

    private Boolean activo;

    @Schema(description = "Fecha de creación en milisegundos (epoch)")
    private Long fechaCreacion;

}
