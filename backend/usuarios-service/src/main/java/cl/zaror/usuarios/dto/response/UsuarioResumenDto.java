package cl.zaror.usuarios.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "UsuarioResumen", description = "Datos mínimos de un usuario, para mostrarlo en reservas, pagos, etc.")
public class UsuarioResumenDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String rolNombre;

}
