package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.remote.ReservaRemotaDto;
import cl.zaror.finanzas.dto.request.PagoRequestDto;
import cl.zaror.finanzas.dto.response.PagoResponseDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.integration.AccesoReserva;
import cl.zaror.finanzas.integration.NotificacionesIntegracion;
import cl.zaror.finanzas.integration.ReservasIntegracion;
import cl.zaror.finanzas.mapper.PagoMapper;
import cl.zaror.finanzas.mapper.PagoMapperImpl;
import cl.zaror.finanzas.model.MetodoPago;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.impl.PagoImpl;
import cl.zaror.finanzas.storage.ComprobanteStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PagoImplTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private ReservasIntegracion reservas;

    @Mock
    private AccesoReserva accesoReserva;

    @Mock
    private NotificacionesIntegracion notificaciones;

    @Spy
    private PagoMapper pagoMapper = new PagoMapperImpl();

    @Mock
    private ComprobanteStorage comprobanteStorage;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private PagoImpl pagoService;

    private final UsuarioActual tesoreria =
            new UsuarioActual(4L, "tesoreria@zaror.test", "TESORERIA", Set.of("PAGO_REGISTRAR", "FINANZAS_VER_DETALLE"));

    private ReservaRemotaDto reserva(String estado, long monto) {
        return new ReservaRemotaDto(10L, 7L, 2L, estado, monto);
    }

    private void guardarDevuelveLoMismo() {
        when(pagoRepository.save(any(Pago.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static void assertEstado(Throwable error, HttpStatus esperado) {
        assertThat(error).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(esperado));
    }

    @Test
    void registrar_guardaElPagoAnombreDeTesoreriaYAvisaAlVecino() {
        when(reservas.obtener(10L)).thenReturn(reserva("CONFIRMADA", 45_000));
        when(pagoRepository.sumarVigentes(10L)).thenReturn(0L);
        guardarDevuelveLoMismo();

        PagoResponseDto respuesta = pagoService.registrar(tesoreria,
                new PagoRequestDto(10L, 20_000L, MetodoPago.TRANSFERENCIA, "  Primer abono "));

        ArgumentCaptor<Pago> captor = ArgumentCaptor.forClass(Pago.class);
        verify(pagoRepository).save(captor.capture());
        Pago guardado = captor.getValue();

        assertThat(guardado.getRegistradoPorId()).isEqualTo(4L);
        assertThat(guardado.getReservaId()).isEqualTo(10L);
        assertThat(guardado.getMetodo()).isEqualTo(MetodoPago.TRANSFERENCIA);
        assertThat(guardado.getObservacion()).isEqualTo("Primer abono");
        assertThat(guardado.getDevuelto()).isFalse();
        assertThat(guardado.getFechaPago()).isNotNull();
        assertThat(respuesta.getMonto()).isEqualTo(20_000L);
        verify(notificaciones).enviar(List.of(7L), "PAGO_REGISTRADO", "Pago registrado",
                "Se registró un pago de $20000 asociado a tu reserva.", 10L);
    }

    @Test
    void registrar_sinMetodo_usaEfectivo() {
        when(reservas.obtener(10L)).thenReturn(reserva("PENDIENTE", 45_000));
        when(pagoRepository.sumarVigentes(10L)).thenReturn(0L);
        guardarDevuelveLoMismo();

        PagoResponseDto respuesta = pagoService.registrar(tesoreria, new PagoRequestDto(10L, 45_000L, null, null));

        assertThat(respuesta.getMetodo()).isEqualTo(MetodoPago.EFECTIVO);
    }

    @Test
    void registrar_conMontoQueSuperaLoPendiente_lanza422YNoGuarda() {
        when(reservas.obtener(10L)).thenReturn(reserva("CONFIRMADA", 45_000));
        when(pagoRepository.sumarVigentes(10L)).thenReturn(30_000L);

        assertThatThrownBy(() -> pagoService.registrar(tesoreria, new PagoRequestDto(10L, 15_001L, null, null)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_ENTITY))
                .hasMessageContaining("15000");
        verify(pagoRepository, never()).save(any(Pago.class));
        verifyNoInteractions(notificaciones);
    }

    @Test
    void registrar_unPagoQueCompletaElMonto_sePermite() {
        when(reservas.obtener(10L)).thenReturn(reserva("CONFIRMADA", 45_000));
        when(pagoRepository.sumarVigentes(10L)).thenReturn(30_000L);
        guardarDevuelveLoMismo();

        PagoResponseDto respuesta = pagoService.registrar(tesoreria, new PagoRequestDto(10L, 15_000L, null, null));

        assertThat(respuesta.getMonto()).isEqualTo(15_000L);
    }

    @Test
    void registrar_sobreReservaSinCosto_lanza422() {
        when(reservas.obtener(10L)).thenReturn(reserva("CONFIRMADA", 0));
        when(pagoRepository.sumarVigentes(10L)).thenReturn(0L);

        assertThatThrownBy(() -> pagoService.registrar(tesoreria, new PagoRequestDto(10L, 1L, null, null)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_ENTITY));
    }

    @Test
    void registrar_sobreReservaCanceladaORechazada_lanza422SinTocarLaBase() {
        when(reservas.obtener(10L)).thenReturn(reserva("CANCELADA", 45_000));

        assertThatThrownBy(() -> pagoService.registrar(tesoreria, new PagoRequestDto(10L, 1_000L, null, null)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_ENTITY));
        verifyNoInteractions(pagoRepository, notificaciones);
    }

    @Test
    void registrar_sobreReservaInexistente_propagaElError404() {
        when(reservas.obtener(99L)).thenThrow(ApiException.noEncontrado("No existe la reserva con id 99"));

        assertThatThrownBy(() -> pagoService.registrar(tesoreria, new PagoRequestDto(99L, 1_000L, null, null)))
                .satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
    }

}
