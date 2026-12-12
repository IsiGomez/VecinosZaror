package cl.zaror.finanzas.service;

import cl.zaror.finanzas.model.EstadoPago;

public final class EstadoPagoCalculadora {

    private EstadoPagoCalculadora() {}

    public static EstadoPago calcular(String estadoReserva, long montoTotal, long pagado) {
        if ("RECHAZADA".equals(estadoReserva) || "CANCELADA".equals(estadoReserva)) {
            return EstadoPago.NO_APLICA;
        }
        if (montoTotal == 0) {
            return EstadoPago.SIN_COSTO;
        }
        if (pagado >= montoTotal) {
            return EstadoPago.PAGADO;
        }
        if (pagado > 0) {
            return EstadoPago.ABONADO;
        }
        return EstadoPago.PENDIENTE;
    }

    public static long pendiente(long montoTotal, long pagado) {
        return Math.max(montoTotal - pagado, 0);
    }

}
