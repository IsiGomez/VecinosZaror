package cl.zaror.reservas.dto.remote;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "UsuarioResumen")
public class UsuarioResumenRemotoDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String rolNombre;

}
