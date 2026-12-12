package cl.zaror.finanzas.service;

import cl.zaror.finanzas.model.EstadoPago;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EstadoPagoCalculadoraTest {

    @Test
    void reservaRechazadaOCancelada_noAplica_aunqueHayaPagos() {
        assertThat(EstadoPagoCalculadora.calcular("RECHAZADA", 45_000, 0)).isEqualTo(EstadoPago.NO_APLICA);
        assertThat(EstadoPagoCalculadora.calcular("CANCELADA", 45_000, 45_000)).isEqualTo(EstadoPago.NO_APLICA);
    }

    @Test
    void reservaSinCosto_esSinCosto() {
        assertThat(EstadoPagoCalculadora.calcular("CONFIRMADA", 0, 0)).isEqualTo(EstadoPago.SIN_COSTO);
    }

    @Test
    void sinPagos_estaPendiente() {
        assertThat(EstadoPagoCalculadora.calcular("PENDIENTE", 45_000, 0)).isEqualTo(EstadoPago.PENDIENTE);
    }

    @Test
    void conPagoParcial_estaAbonada() {
        assertThat(EstadoPagoCalculadora.calcular("CONFIRMADA", 45_000, 1)).isEqualTo(EstadoPago.ABONADO);
        assertThat(EstadoPagoCalculadora.calcular("CONFIRMADA", 45_000, 44_999)).isEqualTo(EstadoPago.ABONADO);
    }

    @Test
    void cuandoLoPagadoAlcanzaElMonto_estaPagada() {
        assertThat(EstadoPagoCalculadora.calcular("CONFIRMADA", 45_000, 45_000)).isEqualTo(EstadoPago.PAGADO);
        assertThat(EstadoPagoCalculadora.calcular("CONFIRMADA", 45_000, 50_000)).isEqualTo(EstadoPago.PAGADO);
    }

    @Test
    void reservaFinalizada_secalculaPorSusPagos() {
        assertThat(EstadoPagoCalculadora.calcular("FINALIZADA", 45_000, 45_000)).isEqualTo(EstadoPago.PAGADO);
        assertThat(EstadoPagoCalculadora.calcular("FINALIZADA", 45_000, 0)).isEqualTo(EstadoPago.PENDIENTE);
    }

    @Test
    void pendiente_nuncaEsNegativo() {
        assertThat(EstadoPagoCalculadora.pendiente(45_000, 15_000)).isEqualTo(30_000);
        assertThat(EstadoPagoCalculadora.pendiente(45_000, 60_000)).isZero();
    }

}
