package cl.zaror.finanzas.dto.remote;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class UsuarioResumenRemotoDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String rolNombre;

}
