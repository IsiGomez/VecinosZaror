package cl.zaror.notificaciones.dto.request;

import cl.zaror.notificaciones.model.TipoNotificacion;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "NotificacionInternaRequest", description = "Aviso pedido por otro servicio (reservas, finanzas). Se crea uno por usuario")
public class NotificacionInternaRequestDto {

    @NotEmpty(message = "Falta al menos un destinatario")
    @Size(max = 1000, message = "Demasiados destinatarios en una sola solicitud")
    private List<@NotNull Long> usuarioIds;

    @NotNull(message = "El tipo es obligatorio")
    private TipoNotificacion tipo;

    @NotBlank(message = "El título es obligatorio")
    @Size(max = 100, message = "El título no puede superar los 100 caracteres")
    private String titulo;

    @NotBlank(message = "El mensaje es obligatorio")
    @Size(max = 500, message = "El mensaje no puede superar los 500 caracteres")
    private String mensaje;

    private Long reservaId;

}
