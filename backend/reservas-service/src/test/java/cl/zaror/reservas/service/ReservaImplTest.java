package cl.zaror.reservas.service;

import cl.zaror.reservas.client.RecintosClient;
import cl.zaror.reservas.client.UsuariosClient;
import cl.zaror.reservas.dto.remote.RecintoRemotoDto;
import cl.zaror.reservas.dto.request.ReservaSolicitudRequestDto;
import cl.zaror.reservas.dto.response.ReservaResponseDto;
import cl.zaror.reservas.exception.ApiException;
import cl.zaror.reservas.integration.FinanzasIntegracion;
import cl.zaror.reservas.integration.NotificacionesIntegracion;
import cl.zaror.reservas.mapper.ReservaMapper;
import cl.zaror.reservas.mapper.ReservaMapperImpl;
import cl.zaror.reservas.model.EstadoReserva;
import cl.zaror.reservas.model.Reserva;
import cl.zaror.reservas.repository.ReservaRepository;
import cl.zaror.reservas.security.Permisos;
import cl.zaror.reservas.security.UsuarioActual;
import cl.zaror.reservas.service.impl.ReservaImpl;
import feign.FeignException;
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
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservaImplTest {

    private static final long INICIO = 1_000L;

    private static final long FIN = 2_000L;

    @Mock
    private ReservaRepository reservaRepository;

    @Mock
    private RecintosClient recintosClient;

    @Mock
    private UsuariosClient usuariosClient;

    @Mock
    private FinanzasIntegracion finanzas;

    @Mock
    private NotificacionesIntegracion notificaciones;

    @Spy
    private ReservaMapper reservaMapper = new ReservaMapperImpl();

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private ReservaImpl reservaService;

    private final UsuarioActual vecino = new UsuarioActual(7L, "vecino@zaror.test", "VECINO",
            Set.of(Permisos.RESERVA_SOLICITAR, Permisos.RESERVA_VER_PROPIAS, Permisos.RESERVA_CANCELAR_PROPIA));

    private final UsuarioActual otroVecino = new UsuarioActual(8L, "otro@zaror.test", "VECINO",
            Set.of(Permisos.RESERVA_SOLICITAR, Permisos.RESERVA_VER_PROPIAS, Permisos.RESERVA_CANCELAR_PROPIA));

    private final UsuarioActual directiva = new UsuarioActual(3L, "directiva@zaror.test", "DIRECTIVA",
            Set.of(Permisos.RESERVA_VER_TODAS, Permisos.RESERVA_GESTIONAR));

    // helpers

    private Reserva reserva(EstadoReserva estado) {
        return new Reserva(1L, 7L, 2L, INICIO, FIN, "Cumpleaños", 20, estado, 45_000L, null, null, 0L, 0L);
    }

    private RecintoRemotoDto recinto(boolean activo, int capacidad) {
        return new RecintoRemotoDto(2L, "Salón Multiuso", "Salón principal", capacidad, 45_000L, activo);
    }

    private ReservaSolicitudRequestDto solicitud(long inicio, long fin, int asistentes) {
        return new ReservaSolicitudRequestDto(2L, inicio, fin, " Cumpleaños ", asistentes);
    }

    private void guardarDevuelveLoMismo() {
        when(reservaRepository.save(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static void assertEstado(Throwable error, HttpStatus esperado) {
        assertThat(error).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(esperado));
    }

    // Solicitar

    @Test
    void solicitar_creaPendienteAnombreDeQuienPideConLaTarifaDelRecinto() {
        when(recintosClient.obtener(2L)).thenReturn(recinto(true, 50));
        when(reservaRepository.contarSolapadas(eq(2L), anyCollection(), eq(INICIO), eq(FIN))).thenReturn(0L);
        guardarDevuelveLoMismo();

        ReservaResponseDto respuesta = reservaService.solicitar(vecino, solicitud(INICIO, FIN, 20));

        ArgumentCaptor<Reserva> captor = ArgumentCaptor.forClass(Reserva.class);
        verify(reservaRepository).save(captor.capture());
        Reserva guardada = captor.getValue();

        assertThat(guardada.getUsuarioId()).isEqualTo(7L);
        assertThat(guardada.getEstado()).isEqualTo(EstadoReserva.PENDIENTE);
        assertThat(guardada.getMontoTotal()).isEqualTo(45_000L);
        assertThat(guardada.getMotivo()).isEqualTo("Cumpleaños");
        assertThat(respuesta.getEstado()).isEqualTo(EstadoReserva.PENDIENTE);
    }

    @Test
    void solicitar_conTerminoAntesDelInicio_lanza400SinConsultarNada() {
        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(FIN, INICIO, 20)))
                .satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
        verifyNoInteractions(recintosClient, reservaRepository);
    }

    @Test
    void solicitar_conRecintoInactivo_lanza422() {
        when(recintosClient.obtener(2L)).thenReturn(recinto(false, 50));

        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(INICIO, FIN, 20)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_CONTENT));
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    @Test
    void solicitar_conRecintoInexistente_lanza422() {
        when(recintosClient.obtener(2L)).thenThrow(mock(FeignException.NotFound.class));

        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(INICIO, FIN, 20)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_CONTENT));
    }

    @Test
    void solicitar_siRecintosNoResponde_lanza503() {
        when(recintosClient.obtener(2L)).thenThrow(mock(FeignException.class));

        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(INICIO, FIN, 20)))
                .satisfies(e -> assertEstado(e, HttpStatus.SERVICE_UNAVAILABLE));
    }

    @Test
    void solicitar_conMasAsistentesQueLaCapacidad_lanza422() {
        when(recintosClient.obtener(2L)).thenReturn(recinto(true, 10));

        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(INICIO, FIN, 11)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_CONTENT))
                .hasMessageContaining("10");
    }

    @Test
    void solicitar_conHorarioOcupado_lanza409YNoGuarda() {
        when(recintosClient.obtener(2L)).thenReturn(recinto(true, 50));
        when(reservaRepository.contarSolapadas(eq(2L), anyCollection(), eq(INICIO), eq(FIN))).thenReturn(1L);

        assertThatThrownBy(() -> reservaService.solicitar(vecino, solicitud(INICIO, FIN, 20)))
                .satisfies(e -> assertEstado(e, HttpStatus.CONFLICT));
        verify(reservaRepository, never()).save(any(Reserva.class));
    }

    // confirmar / rechazar

    @Test
    void confirmar_cambiaElEstadoYAvisaAlVecino() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
        guardarDevuelveLoMismo();

        ReservaResponseDto respuesta = reservaService.confirmar(directiva, 1L, null);

        assertThat(respuesta.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);
        assertThat(respuesta.getGestionadaPorId()).isEqualTo(3L);
        verify(notificaciones).avisarAlVecino(7L, "RESERVA_CONFIRMADA", "Reserva confirmada",
                "Tu solicitud fue aprobada.", 1L);
        verifyNoInteractions(finanzas);
    }

    @Test
    void confirmar_unaReservaYaGestionada_lanza409() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.CONFIRMADA)));

        assertThatThrownBy(() -> reservaService.confirmar(directiva, 1L, null))
                .satisfies(e -> assertEstado(e, HttpStatus.CONFLICT));
        verify(reservaRepository, never()).save(any(Reserva.class));
        verifyNoInteractions(notificaciones);
    }

    @Test
    void rechazar_devuelveLosPagosYAvisaConLaObservacion() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
        guardarDevuelveLoMismo();

        ReservaResponseDto respuesta = reservaService.rechazar(directiva, 1L, "  Ese día hay mantención ");

        assertThat(respuesta.getEstado()).isEqualTo(EstadoReserva.RECHAZADA);
        assertThat(respuesta.getObservacion()).isEqualTo("Ese día hay mantención");
        verify(finanzas).devolverPagos(1L, 7L, "rechazada");
        verify(notificaciones).avisarAlVecino(7L, "RESERVA_RECHAZADA", "Reserva rechazada",
                "Ese día hay mantención", 1L);
    }

    @Test
    void rechazar_siFinanzasFalla_propagaElErrorYNoAvisa() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
        guardarDevuelveLoMismo();
        doThrow(ApiException.servicioNoDisponible("finanzas caído")).when(finanzas).devolverPagos(1L, 7L, "rechazada");

        assertThatThrownBy(() -> reservaService.rechazar(directiva, 1L, null))
                .satisfies(e -> assertEstado(e, HttpStatus.SERVICE_UNAVAILABLE));
        verifyNoInteractions(notificaciones);
    }

    // Cancelar

    @Test
    void cancelar_porElDueno_devuelvePagosSinAvisarseAsiMismo() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.CONFIRMADA)));
        guardarDevuelveLoMismo();

        ReservaResponseDto respuesta = reservaService.cancelar(vecino, 1L, null);

        assertThat(respuesta.getEstado()).isEqualTo(EstadoReserva.CANCELADA);
        assertThat(respuesta.getGestionadaPorId()).isNull();
        verify(finanzas).devolverPagos(1L, 7L, "cancelada");
        verifyNoInteractions(notificaciones);
    }

    @Test
    void cancelar_porLaDirectiva_devuelvePagosYAvisaAlVecino() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));
        guardarDevuelveLoMismo();

        ReservaResponseDto respuesta = reservaService.cancelar(directiva, 1L, null);

        assertThat(respuesta.getEstado()).isEqualTo(EstadoReserva.CANCELADA);
        assertThat(respuesta.getGestionadaPorId()).isEqualTo(3L);
        verify(finanzas).devolverPagos(1L, 7L, "cancelada");
        verify(notificaciones).avisarAlVecino(7L, "RESERVA_CANCELADA", "Reserva cancelada",
                "Tu reserva fue cancelada por la Directiva.", 1L);
    }

    @Test
    void cancelar_laReservaDeOtroSinPermisoDeGestion_lanza403() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));

        assertThatThrownBy(() -> reservaService.cancelar(otroVecino, 1L, null))
                .satisfies(e -> assertEstado(e, HttpStatus.FORBIDDEN));
        verifyNoInteractions(finanzas, notificaciones);
    }

    @Test
    void cancelar_unaReservaRechazada_lanza409() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.RECHAZADA)));

        assertThatThrownBy(() -> reservaService.cancelar(vecino, 1L, null))
                .satisfies(e -> assertEstado(e, HttpStatus.CONFLICT));
        verifyNoInteractions(finanzas);
    }

    // Consultas

    @Test
    void obtener_laReservaDeOtroVecino_lanza403() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));

        assertThatThrownBy(() -> reservaService.obtener(otroVecino, 1L))
                .satisfies(e -> assertEstado(e, HttpStatus.FORBIDDEN));
    }

    @Test
    void obtener_laPropia_laEntrega() {
        when(reservaRepository.findById(1L)).thenReturn(Optional.of(reserva(EstadoReserva.PENDIENTE)));

        assertThat(reservaService.obtener(vecino, 1L).getId()).isEqualTo(1L);
    }

    @Test
    void obtener_conIdInexistente_lanza404() {
        when(reservaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reservaService.obtener(directiva, 99L))
                .satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
    }

    @Test
    void ocupacion_conRangoInvertido_lanza400() {
        assertThatThrownBy(() -> reservaService.ocupacion(2L, FIN, INICIO))
                .satisfies(e -> assertEstado(e, HttpStatus.BAD_REQUEST));
        verifyNoInteractions(reservaRepository);
    }

    @Test
    void obtenerInternas_devuelveLosDatosMinimosDeLasReservas() {
        when(reservaRepository.findAllById(List.of(1L))).thenReturn(List.of(reserva(EstadoReserva.CONFIRMADA)));

        assertThat(reservaService.obtenerInternas(List.of(1L))).singleElement().satisfies(r -> {
            assertThat(r.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);
            assertThat(r.getMontoTotal()).isEqualTo(45_000L);
            assertThat(r.getUsuarioId()).isEqualTo(7L);
        });
    }

    @Test
    void obtenerInternas_sinIds_noConsultaNada() {
        assertThat(reservaService.obtenerInternas(List.of())).isEmpty();
        assertThat(reservaService.obtenerInternas(null)).isEmpty();
        verifyNoInteractions(reservaRepository);
    }

}
