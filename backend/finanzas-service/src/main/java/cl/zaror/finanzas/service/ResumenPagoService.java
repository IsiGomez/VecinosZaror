package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.response.ResumenPagoReservaDto;
import cl.zaror.finanzas.security.UsuarioActual;

import java.util.List;

public interface ResumenPagoService {

    ResumenPagoReservaDto resumen(UsuarioActual actual, Long reservaId);

    List<ResumenPagoReservaDto> resumenes(UsuarioActual actual, List<Long> reservaIds);

}
