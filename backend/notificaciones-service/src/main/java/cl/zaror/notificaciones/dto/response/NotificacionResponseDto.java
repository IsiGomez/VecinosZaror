package cl.zaror.notificaciones.dto.response;

import cl.zaror.notificaciones.model.TipoNotificacion;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "NotificacionResponse")
public class NotificacionResponseDto {

    private Long id;

    private TipoNotificacion tipo;

    private String titulo;

    private String mensaje;

    private Long reservaId;

    private Boolean leida;

    @Schema(description = "Milisegundos (epoch)")
    private Long fechaCreacion;

}
