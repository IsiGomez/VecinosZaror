package cl.zaror.finanzas.dto.remote;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class ReservaRemotaDto {

    private Long id;

    private Long usuarioId;

    private Long recintoId;

    private String estado;

    private Long montoTotal;

}
