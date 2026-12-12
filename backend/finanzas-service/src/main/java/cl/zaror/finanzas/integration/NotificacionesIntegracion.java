package cl.zaror.finanzas.integration;

import cl.zaror.finanzas.client.NotificacionesClient;
import cl.zaror.finanzas.dto.remote.NotificacionRequestDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class NotificacionesIntegracion {

    private final NotificacionesClient notificacionesClient;

    private final boolean habilitada;

    public NotificacionesIntegracion(NotificacionesClient notificacionesClient,
                                     @Value("${integraciones.notificaciones.habilitada:false}") boolean habilitada) {
        this.notificacionesClient = notificacionesClient;
        this.habilitada = habilitada;
    }

    public void enviar(List<Long> usuarioIds, String tipo, String titulo, String mensaje, Long reservaId) {
        if (usuarioIds == null || usuarioIds.isEmpty()) {
            return;
        }
        if (!habilitada) {
            log.warn("Integración con notificaciones desactivada: no se envía el aviso {} de la reserva {}", tipo, reservaId);
            return;
        }
        try {
            notificacionesClient.enviar(new NotificacionRequestDto(usuarioIds, tipo, titulo, mensaje, reservaId));
        } catch (Exception e) {
            log.warn("No se pudo enviar el aviso {} de la reserva {}: {}", tipo, reservaId, e.getMessage());
        }
    }

}
