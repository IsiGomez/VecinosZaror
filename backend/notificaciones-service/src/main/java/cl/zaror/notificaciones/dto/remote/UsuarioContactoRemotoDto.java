package cl.zaror.notificaciones.dto.remote;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class UsuarioContactoRemotoDto {

    private Long id;

    private String nombre;

    private String apellido;

    private String email;

    private Boolean activo;

}
