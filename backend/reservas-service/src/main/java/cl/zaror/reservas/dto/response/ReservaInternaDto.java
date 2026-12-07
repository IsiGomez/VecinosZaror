package cl.zaror.reservas.dto.response;

import cl.zaror.reservas.model.EstadoReserva;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Lo que finanzas necesitan saber de una reserva. */
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class ReservaInternaDto {

    private Long id;

    private Long usuarioId;

    private Long recintoId;

    private EstadoReserva estado;

    private Long montoTotal;

}
