package cl.zaror.finanzas.integration;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.security.Permisos;
import cl.zaror.finanzas.security.UsuarioActual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AccesoReserva {

    private final ReservasIntegracion reservasIntegracion;

    public static boolean esPersonal(UsuarioActual actual) {
        return actual.tienePermiso(Permisos.RESERVA_VER_TODAS)
                || actual.tienePermiso(Permisos.FINANZAS_VER_DETALLE)
                || actual.tienePermiso(Permisos.PAGO_REGISTRAR);
    }

    public ReservaRemotaDto exigir(UsuarioActual actual, Long reservaId) {
        ReservaRemotaDto reserva = reservasIntegracion.obtener(reservaId);
        if (!esPersonal(actual) && !actual.esElMismo(reserva.getUsuarioId())) {
            throw ApiException.accesoDenegado("No puedes ver los pagos de esta reserva");
        }
        return reserva;
    }

}
