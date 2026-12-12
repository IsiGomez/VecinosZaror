package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.DevolverPagosRequestDto;
import cl.zaror.finanzas.integration.NotificacionesIntegracion;
import cl.zaror.finanzas.integration.UsuariosIntegracion;
import cl.zaror.finanzas.model.MetodoPago;
import cl.zaror.finanzas.model.Pago;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.service.impl.DevolucionImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevolucionImplTest {

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private UsuariosIntegracion usuarios;

    @Mock
    private NotificacionesIntegracion notificaciones;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private DevolucionImpl devolucionService;

    private Pago pago(long id, long monto) {
        return new Pago(id, 10L, monto, MetodoPago.EFECTIVO, 1_000L, null, null, null, 4L, false, null);
    }

    @Test
    void devolver_marcaLosPagosVigentesYAvisaAlVecinoYATesoreria() {
        Pago p1 = pago(1L, 20_000);
        Pago p2 = pago(2L, 10_000);
        when(pagoRepository.findByReservaIdAndDevueltoFalse(10L)).thenReturn(List.of(p1, p2));
        // Tesorería incluye al propio vecino (7): no debe recibir el aviso de Tesorería
        when(usuarios.idsConPermiso("PAGO_REGISTRAR")).thenReturn(List.of(4L, 7L));
        when(usuarios.nombreCompleto(7L)).thenReturn("Vecina Demo");

        devolucionService.devolverPagosDeReserva(new DevolverPagosRequestDto(10L, 7L, "cancelada"));

        assertThat(p1.getDevuelto()).isTrue();
        assertThat(p2.getDevuelto()).isTrue();
        assertThat(p1.getFechaDevolucion()).isNotNull();
        verify(pagoRepository).saveAll(List.of(p1, p2));
        verify(notificaciones).enviar(List.of(7L), "PAGO_DEVUELTO", "Pago devuelto",
                "Tu reserva #10 fue cancelada, por lo que se te devuelve el pago de $30000.", 10L);
        verify(notificaciones).enviar(List.of(4L), "PAGO_DEVUELTO", "Pago devuelto",
                "La reserva #10 fue cancelada: se devuelve $30000 a Vecina Demo.", 10L);
    }

    @Test
    void devolver_sinPagosVigentes_noHaceNadaNiAvisa() {
        when(pagoRepository.findByReservaIdAndDevueltoFalse(10L)).thenReturn(List.of());

        devolucionService.devolverPagosDeReserva(new DevolverPagosRequestDto(10L, 7L, "rechazada"));

        verify(pagoRepository, never()).saveAll(List.of());
        verifyNoInteractions(notificaciones, usuarios);
    }

    @Test
    void devolver_siElUnicoDeTesoreriaEsElVecino_soloAvisaAlVecino() {
        when(pagoRepository.findByReservaIdAndDevueltoFalse(10L)).thenReturn(List.of(pago(1L, 5_000)));
        when(usuarios.idsConPermiso("PAGO_REGISTRAR")).thenReturn(List.of(7L));

        devolucionService.devolverPagosDeReserva(new DevolverPagosRequestDto(10L, 7L, "rechazada"));

        verify(notificaciones).enviar(List.of(7L), "PAGO_DEVUELTO", "Pago devuelto",
                "Tu reserva #10 fue rechazada, por lo que se te devuelve el pago de $5000.", 10L);
        verify(notificaciones, never()).enviar(List.of(), "PAGO_DEVUELTO", "Pago devuelto", "", 10L);
    }

}
