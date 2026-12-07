package cl.zaror.reservas.dto.remote;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class DevolverPagosRequestDto {

    private Long reservaId;

    private Long usuarioId;

    private String motivo;

}
