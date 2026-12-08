package cl.zaror.finanzas.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Pedido interno de reservas-service cuando una reserva se rechaza o se cancela. */
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class DevolverPagosRequestDto {

    @NotNull
    private Long reservaId;

    @NotNull
    private Long usuarioId;

    @NotBlank
    @Size(max = 20)
    private String motivo;

}
