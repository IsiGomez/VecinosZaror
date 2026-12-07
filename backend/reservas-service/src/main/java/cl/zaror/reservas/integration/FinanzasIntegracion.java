package cl.zaror.reservas.integration;

import cl.zaror.reservas.client.FinanzasClient;
import cl.zaror.reservas.dto.remote.DevolverPagosRequestDto;
import cl.zaror.reservas.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class FinanzasIntegracion {

    private final FinanzasClient finanzasClient;

    private final boolean habilitada;

    public FinanzasIntegracion(FinanzasClient finanzasClient,
                               @Value("${integraciones.finanzas.habilitada:false}") boolean habilitada) {
        this.finanzasClient = finanzasClient;
        this.habilitada = habilitada;
    }

    public void devolverPagos(Long reservaId, Long usuarioId, String motivo) {
        if (!habilitada) {
            return;
        }
        try {
            finanzasClient.devolverPagos(new DevolverPagosRequestDto(reservaId, usuarioId, motivo));
        } catch (Exception e) {
            throw ApiException.servicioNoDisponible("No se pudo devolver el pago de la reserva. Intenta nuevamente");
        }
    }

}
