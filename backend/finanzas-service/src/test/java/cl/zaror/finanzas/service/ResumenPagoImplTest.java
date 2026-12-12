package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.dto.response.ResumenPagoReservaDto;
import cl.zaror.finanzas.integration.AccesoReserva;
import cl.zaror.finanzas.integration.ReservasIntegracion;
import cl.zaror.finanzas.model.EstadoPago;
import cl.zaror.finanzas.model.MetodoPago;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.impl.ResumenPagoImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResumenPagoImplTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private ReservasIntegracion reservasIntegracion;

    @Mock
    private AccesoReserva accesoReserva;

    @InjectMocks
    private ResumenPagoImpl resumenService;

    private final UsuarioActual tesoreria =
            new UsuarioActual(4L, "tesoreria@zaror.test", "TESORERIA", Set.of("PAGO_REGISTRAR"));

    private final UsuarioActual vecino =
            new UsuarioActual(7L, "vecino@zaror.test", "VECINO", Set.of("RESERVA_VER_PROPIAS"));

    private Pago pago(long id, long reservaId, long monto, boolean devuelto) {
        return new Pago(id, reservaId, monto, MetodoPago.EFECTIVO, 1_000L, null, null, null, 4L, devuelto, null);
    }

    @Test
    void resumen_separaLoPagadoDeLoDevueltoYCalculaElEstado() {
        ReservaRemotaDto reserva = new ReservaRemotaDto(10L, 7L, 2L, "CONFIRMADA", 45_000L);
        when(accesoReserva.exigir(tesoreria, 10L)).thenReturn(reserva);
        when(pagoRepository.findByReservaId(org.mockito.ArgumentMatchers.eq(10L), org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(pago(1L, 10L, 20_000, false), pago(2L, 10L, 5_000, true)));

        ResumenPagoReservaDto resumen = resumenService.resumen(tesoreria, 10L);

        assertThat(resumen.getPagado()).isEqualTo(20_000L);
        assertThat(resumen.getDevuelto()).isEqualTo(5_000L);
        assertThat(resumen.getPendiente()).isEqualTo(25_000L);
        assertThat(resumen.getEstadoPago()).isEqualTo(EstadoPago.ABONADO);
    }

    @Test
    void resumenes_unVecino_veSoloSusReservas() {
        when(reservasIntegracion.obtenerVarias(List.of(10L, 11L))).thenReturn(List.of(
                new ReservaRemotaDto(10L, 7L, 2L, "CONFIRMADA", 45_000L),
                new ReservaRemotaDto(11L, 8L, 2L, "CONFIRMADA", 45_000L)));
        when(pagoRepository.findByReservaIdIn(List.of(10L))).thenReturn(List.of(pago(1L, 10L, 45_000, false)));

        List<ResumenPagoReservaDto> resumenes = resumenService.resumenes(vecino, List.of(10L, 11L));

        assertThat(resumenes).singleElement().satisfies(r -> {
            assertThat(r.getReservaId()).isEqualTo(10L);
            assertThat(r.getEstadoPago()).isEqualTo(EstadoPago.PAGADO);
        });
    }

    @Test
    void resumenes_elPersonal_veTodasYLasSinPagosQuedanPendientes() {
        when(reservasIntegracion.obtenerVarias(List.of(10L, 11L))).thenReturn(List.of(
                new ReservaRemotaDto(10L, 7L, 2L, "CONFIRMADA", 45_000L),
                new ReservaRemotaDto(11L, 8L, 2L, "CANCELADA", 45_000L)));
        when(pagoRepository.findByReservaIdIn(List.of(10L, 11L))).thenReturn(List.of());

        List<ResumenPagoReservaDto> resumenes = resumenService.resumenes(tesoreria, List.of(10L, 11L));

        assertThat(resumenes).extracting(ResumenPagoReservaDto::getEstadoPago)
                .containsExactly(EstadoPago.PENDIENTE, EstadoPago.NO_APLICA);
    }

    @Test
    void resumenes_sinIds_noConsultaNada() {
        assertThat(resumenService.resumenes(tesoreria, List.of())).isEmpty();
        assertThat(resumenService.resumenes(tesoreria, null)).isEmpty();
        verifyNoInteractions(reservasIntegracion, pagoRepository);
    }

}
