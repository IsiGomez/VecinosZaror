package cl.zaror.finanzas.service.impl;

import cl.zaror.finanzas.dto.request.DevolverPagosRequestDto;
import cl.zaror.finanzas.integration.NotificacionesIntegracion;
import cl.zaror.finanzas.integration.UsuariosIntegracion;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.Permisos;
import cl.zaror.finanzas.service.DevolucionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Slf4j
@Service
public class DevolucionImpl implements DevolucionService {

    private final PagoRepository pagoRepository;

    private final UsuariosIntegracion usuarios;

    private final NotificacionesIntegracion notificaciones;

    private final TransactionTemplate transaccion;

    public DevolucionImpl(PagoRepository pagoRepository,
                          UsuariosIntegracion usuarios,
                          NotificacionesIntegracion notificaciones,
                          PlatformTransactionManager transactionManager) {
        this.pagoRepository = pagoRepository;
        this.usuarios = usuarios;
        this.notificaciones = notificaciones;
        this.transaccion = new TransactionTemplate(transactionManager);
    }

    @Override
    public void devolverPagosDeReserva(DevolverPagosRequestDto dto) {
        Long reservaId = dto.getReservaId();

        Long total = transaccion.execute(status -> {
            List<Pago> vigentes = pagoRepository.findByReservaIdAndDevueltoFalse(reservaId);
            if (vigentes.isEmpty()) {
                return 0L;
            }
            long suma = vigentes.stream().mapToLong(Pago::getMonto).sum();
            long ahora = System.currentTimeMillis();
            vigentes.forEach(p -> {
                p.setDevuelto(true);
                p.setFechaDevolucion(ahora);
            });
            pagoRepository.saveAll(vigentes);
            return suma;
        });

        if (total == null || total == 0L) {
            log.info("La reserva {} no tenía pagos vigentes: no hay nada que devolver", reservaId);
            return;
        }

        avisar(dto, total);
    }

    private void avisar(DevolverPagosRequestDto dto, long total) {
        Long reservaId = dto.getReservaId();
        Long vecinoId = dto.getUsuarioId();

        notificaciones.enviar(
                List.of(vecinoId),
                "PAGO_DEVUELTO",
                "Pago devuelto",
                "Tu reserva #" + reservaId + " fue " + dto.getMotivo() + ", por lo que se te devuelve el pago de $" + total + ".",
                reservaId);

        List<Long> tesoreria = usuarios.idsConPermiso(Permisos.PAGO_REGISTRAR).stream()
                .filter(id -> !id.equals(vecinoId))
                .toList();
        if (!tesoreria.isEmpty()) {
            notificaciones.enviar(
                    tesoreria,
                    "PAGO_DEVUELTO",
                    "Pago devuelto",
                    "La reserva #" + reservaId + " fue " + dto.getMotivo() + ": se devuelve $" + total
                            + " a " + usuarios.nombreCompleto(vecinoId) + ".",
                    reservaId);
        }
    }

}
