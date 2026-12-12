package cl.zaror.reservas.dto.response;

import cl.zaror.reservas.dto.remote.RecintoRemotoDto;
import cl.zaror.reservas.dto.remote.UsuarioResumenRemotoDto;
import cl.zaror.reservas.model.EstadoReserva;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "ReservaResponse", description = "Reserva con el solicitante y el recinto")
public class ReservaResponseDto {

    private Long id;

    private Long usuarioId;

    private Long recintoId;

    private Long fechaHoraInicio;

    private Long fechaHoraFin;

    private String motivo;

    private Integer numeroAsistentes;

    private EstadoReserva estado;

    private Long montoTotal;

    private Long gestionadaPorId;

    private String observacion;

    private Long fechaSolicitud;

    @Schema(description = "Puede venir null si usuarios-service no respondió")
    private UsuarioResumenRemotoDto solicitante;

    @Schema(description = "Puede venir null si recintos-service no respondió")
    private RecintoRemotoDto recinto;

}
