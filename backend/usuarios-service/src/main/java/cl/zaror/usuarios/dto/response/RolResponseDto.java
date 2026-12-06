package cl.zaror.usuarios.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "RolResponse", description = "Rol con sus permisos")
public class RolResponseDto {

    private Long id;

    private String nombre;

    private String descripcion;

    private List<PermisoResponseDto> permisos;

}
