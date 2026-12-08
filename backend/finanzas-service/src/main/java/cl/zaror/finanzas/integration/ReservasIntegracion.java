package cl.zaror.finanzas.integration;

import cl.zaror.finanzas.client.ReservasClient;
import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.exception.ApiException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ReservasIntegracion {

    private final ReservasClient reservasClient;

    public ReservaRemotaDto obtener(Long id) {
        try {
            ReservaRemotaDto reserva = reservasClient.obtener(id);
            if (reserva == null) {
                throw ApiException.noEncontrado("No existe la reserva con id " + id);
            }
            return reserva;
        } catch (FeignException.NotFound e) {
            throw ApiException.noEncontrado("No existe la reserva con id " + id);
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudo consultar la reserva. Intenta nuevamente");
        }
    }

    public List<ReservaRemotaDto> obtenerVarias(List<Long> ids) {
        try {
            return reservasClient.obtenerVarias(ids);
        } catch (FeignException e) {
            throw ApiException.servicioNoDisponible("No se pudieron consultar las reservas. Intenta nuevamente");
        }
    }

}
