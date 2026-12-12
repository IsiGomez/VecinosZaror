package cl.zaror.finanzas.dto.remote;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class NotificacionRequestDto {

    private List<Long> usuarioIds;

    private String tipo;

    private String titulo;

    private String mensaje;

    private Long reservaId;

}
