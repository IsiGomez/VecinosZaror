package cl.zaror.finanzas.service.impl;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.dto.response.ResumenPagoReservaDto;
import cl.zaror.finanzas.integration.AccesoReserva;
import cl.zaror.finanzas.integration.ReservasIntegracion;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.EstadoPagoCalculadora;
import cl.zaror.finanzas.service.ResumenPagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ResumenPagoImpl implements ResumenPagoService {

    private final PagoRepository pagoRepository;

    private final ReservasIntegracion reservasIntegracion;

    private final AccesoReserva accesoReserva;

    @Override
    public ResumenPagoReservaDto resumen(UsuarioActual actual, Long reservaId) {
        ReservaRemotaDto reserva = accesoReserva.exigir(actual, reservaId);
        return construir(reserva, pagoRepository.findByReservaId(reservaId, Sort.unsorted()));
    }

    @Override
    public List<ResumenPagoReservaDto> resumenes(UsuarioActual actual, List<Long> reservaIds) {
        if (reservaIds == null || reservaIds.isEmpty()) {
            return List.of();
        }

        boolean personal = AccesoReserva.esPersonal(actual);
        List<ReservaRemotaDto> visibles = reservasIntegracion.obtenerVarias(reservaIds).stream()
                .filter(r -> personal || actual.esElMismo(r.getUsuarioId()))
                .toList();
        if (visibles.isEmpty()) {
            return List.of();
        }

        Map<Long, List<Pago>> pagosPorReserva = pagoRepository
                .findByReservaIdIn(visibles.stream().map(ReservaRemotaDto::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(Pago::getReservaId));

        return visibles.stream()
                .map(r -> construir(r, pagosPorReserva.getOrDefault(r.getId(), List.of())))
                .toList();
    }

    private ResumenPagoReservaDto construir(ReservaRemotaDto reserva, List<Pago> pagos) {
        long pagado = pagos.stream()
                .filter(p -> !Boolean.TRUE.equals(p.getDevuelto()))
                .mapToLong(Pago::getMonto)
                .sum();
        long devuelto = pagos.stream()
                .filter(p -> Boolean.TRUE.equals(p.getDevuelto()))
                .mapToLong(Pago::getMonto)
                .sum();
        long montoTotal = reserva.getMontoTotal() == null ? 0 : reserva.getMontoTotal();

        return new ResumenPagoReservaDto(
                reserva.getId(),
                montoTotal,
                pagado,
                devuelto,
                EstadoPagoCalculadora.pendiente(montoTotal, pagado),
                EstadoPagoCalculadora.calcular(reserva.getEstado(), montoTotal, pagado));
    }

}
