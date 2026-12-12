package cl.zaror.reservas.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "ReservaSolicitudRequest", description = "Solicitud de arriendo.")
public class ReservaSolicitudRequestDto {

    @NotNull(message = "El recinto es obligatorio")
    private Long recintoId;

    @Schema(description = "Inicio en milisegundos (epoch)")
    @NotNull(message = "La fecha y hora de inicio es obligatoria")
    private Long fechaHoraInicio;

    @Schema(description = "Término en milisegundos (epoch)")
    @NotNull(message = "La fecha y hora de término es obligatoria")
    private Long fechaHoraFin;

    @NotBlank(message = "El motivo es obligatorio")
    @Size(max = 255, message = "El motivo no puede superar los 255 caracteres")
    private String motivo;

    @NotNull(message = "El número de asistentes es obligatorio")
    @Min(value = 1, message = "Los asistentes deben ser al menos 1")
    private Integer numeroAsistentes;

}
