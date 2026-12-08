package cl.zaror.finanzas.dto.response;

import cl.zaror.finanzas.model.EstadoPago;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
@Schema(name = "ResumenPagoReserva", description = "Cómo va el pago de una reserva")
public class ResumenPagoReservaDto {

    private Long reservaId;

    private Long montoTotal;

    @Schema(description = "Suma de los pagos vigentes")
    private Long pagado;

    @Schema(description = "Suma de los pagos que se devolvieron por rechazo o cancelación")
    private Long devuelto;

    @Schema(description = "Lo que falta por pagar")
    private Long pendiente;

    private EstadoPago estadoPago;

}
