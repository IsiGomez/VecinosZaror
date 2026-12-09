package cl.zaror.notificaciones.dto.request;

import cl.zaror.notificaciones.model.Destinatario;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "AvisoRequest", description = "Aviso general que envía Secretaría o Directiva")
public class AvisoRequestDto {

    @NotBlank(message = "Escribe un título")
    @Size(max = 60, message = "El título no puede superar los 60 caracteres")
    private String titulo;

    @NotBlank(message = "Escribe el mensaje")
    @Size(max = 300, message = "El mensaje no puede superar los 300 caracteres")
    private String mensaje;

    @NotNull(message = "Indica a quién se envía")
    private Destinatario destinatario;

}
