package cl.zaror.notificaciones.service;

import cl.zaror.notificaciones.dto.request.AvisoRequestDto;
import cl.zaror.notificaciones.dto.request.NotificacionInternaRequestDto;
import cl.zaror.notificaciones.dto.response.AvisoEnviadoDto;
import cl.zaror.notificaciones.dto.response.NotificacionResponseDto;
import cl.zaror.notificaciones.exception.ApiException;
import cl.zaror.notificaciones.integration.UsuariosIntegracion;
import cl.zaror.notificaciones.mapper.NotificacionMapper;
import cl.zaror.notificaciones.mapper.NotificacionMapperImpl;
import cl.zaror.notificaciones.model.Destinatario;
import cl.zaror.notificaciones.model.Notificacion;
import cl.zaror.notificaciones.model.TipoNotificacion;
import cl.zaror.notificaciones.repository.NotificacionRepository;
import cl.zaror.notificaciones.security.UsuarioActual;
import cl.zaror.notificaciones.service.impl.NotificacionImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionImplTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuariosIntegracion usuarios;

    @Spy
    private NotificacionMapper notificacionMapper = new NotificacionMapperImpl();

    @Captor
    private ArgumentCaptor<List<Notificacion>> avisosCaptor;

    @Captor
    private ArgumentCaptor<Pageable> paginaCaptor;

    @InjectMocks
    private NotificacionImpl notificacionService;

    private final UsuarioActual vecino = new UsuarioActual(7L, "vecino@zaror.test", "VECINO", Set.of());

    private final UsuarioActual directiva = new UsuarioActual(3L, "directiva@zaror.test", "DIRECTIVA", Set.of("AVISO_ENVIAR"));

    private Notificacion aviso(long id, long usuarioId, boolean leida) {
        return new Notificacion(id, usuarioId, TipoNotificacion.GENERAL, "Título", "Mensaje", null, leida, 1_000L);
    }

    private static void assertEstado(Throwable error, HttpStatus esperado) {
        assertThat(error).isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(esperado));
    }

    // Bandeja

    @Test
    void listarMias_pideSoloLosDeQuienConsultaOrdenadosPorFechaDescendente() {
        when(notificacionRepository.findByUsuarioId(eq(7L), any(Pageable.class))).thenReturn(List.of(aviso(1L, 7L, false)));

        List<NotificacionResponseDto> lista = notificacionService.listarMias(vecino);

        verify(notificacionRepository).findByUsuarioId(eq(7L), paginaCaptor.capture());
        assertThat(paginaCaptor.getValue().getPageSize()).isEqualTo(200);
        assertThat(paginaCaptor.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "fechaCreacion"));
        assertThat(lista).singleElement().satisfies(n -> {
            assertThat(n.getId()).isEqualTo(1L);
            assertThat(n.getLeida()).isFalse();
        });
    }

    @Test
    void contarNoLeidas_cuentaLosDeQuienConsulta() {
        when(notificacionRepository.countByUsuarioIdAndLeidaFalse(7L)).thenReturn(3L);

        assertThat(notificacionService.contarNoLeidas(vecino)).isEqualTo(3L);
    }

    @Test
    void marcarLeida_marcaUnAvisoPropio() {
        Notificacion propio = aviso(5L, 7L, false);
        when(notificacionRepository.findByIdAndUsuarioId(5L, 7L)).thenReturn(Optional.of(propio));

        notificacionService.marcarLeida(vecino, 5L);

        assertThat(propio.getLeida()).isTrue();
        verify(notificacionRepository).save(propio);
    }

    @Test
    void marcarLeida_unAvisoDeOtraPersona_esComoSiNoExistiera() {
        when(notificacionRepository.findByIdAndUsuarioId(5L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificacionService.marcarLeida(vecino, 5L))
                .satisfies(e -> assertEstado(e, HttpStatus.NOT_FOUND));
        verify(notificacionRepository, never()).save(any(Notificacion.class));
    }

    @Test
    void marcarTodasLeidas_devuelveCuantosCambiaron() {
        when(notificacionRepository.marcarTodasLeidas(7L)).thenReturn(4);

        assertThat(notificacionService.marcarTodasLeidas(vecino)).isEqualTo(4);
    }

    // Avisos generales

    @Test
    void enviarAviso_llegaAlGrupoSinIncluirAQuienLoEnvia() {
        when(usuarios.idsPorRoles(Destinatario.DIRECTIVA.getRoles())).thenReturn(List.of(3L, 4L, 5L, 4L));

        AvisoEnviadoDto respuesta = notificacionService.enviarAviso(directiva,
                new AvisoRequestDto("  Reunión ", "  El jueves a las 19:00 ", Destinatario.DIRECTIVA));

        verify(notificacionRepository).saveAll(avisosCaptor.capture());
        List<Notificacion> guardados = avisosCaptor.getValue();

        assertThat(respuesta.getEnviados()).isEqualTo(2);
        assertThat(guardados).extracting(Notificacion::getUsuarioId).containsExactly(4L, 5L);
        assertThat(guardados).allSatisfy(n -> {
            assertThat(n.getTipo()).isEqualTo(TipoNotificacion.GENERAL);
            assertThat(n.getTitulo()).isEqualTo("Reunión");
            assertThat(n.getMensaje()).isEqualTo("El jueves a las 19:00");
            assertThat(n.getLeida()).isFalse();
            assertThat(n.getReservaId()).isNull();
        });
    }

    @Test
    void enviarAviso_siSoloEstaQuienLoEnvia_lanza422() {
        when(usuarios.idsPorRoles(Destinatario.DIRECTIVA.getRoles())).thenReturn(List.of(3L));

        assertThatThrownBy(() -> notificacionService.enviarAviso(directiva,
                new AvisoRequestDto("Título", "Mensaje", Destinatario.DIRECTIVA)))
                .satisfies(e -> assertEstado(e, HttpStatus.UNPROCESSABLE_CONTENT));
        verify(notificacionRepository, never()).saveAll(any());
    }

    @Test
    void enviarAviso_siUsuariosNoResponde_propaga503SinGuardarNada() {
        when(usuarios.idsPorRoles(Destinatario.TODOS.getRoles()))
                .thenThrow(ApiException.servicioNoDisponible("usuarios caído"));

        assertThatThrownBy(() -> notificacionService.enviarAviso(directiva,
                new AvisoRequestDto("Título", "Mensaje", Destinatario.TODOS)))
                .satisfies(e -> assertEstado(e, HttpStatus.SERVICE_UNAVAILABLE));
        verify(notificacionRepository, never()).saveAll(any());
    }

    @Test
    void destinatario_losGruposTienenLosMismosRolesQueLaApp() {
        assertThat(Destinatario.TODOS.getRoles()).containsExactly("VECINO", "SECRETARIA", "TESORERIA", "DIRECTIVA");
        assertThat(Destinatario.VECINOS.getRoles()).containsExactly("VECINO");
        assertThat(Destinatario.DIRECTIVA.getRoles()).containsExactly("SECRETARIA", "TESORERIA", "DIRECTIVA");
    }

    // Avisos pedidos por otros servicios

    @Test
    void crear_haceUnAvisoPorUsuarioSinRepetir() {
        int creados = notificacionService.crear(new NotificacionInternaRequestDto(
                List.of(7L, 7L, 4L), TipoNotificacion.PAGO_REGISTRADO, " Pago registrado ", " Se registró un pago ", 10L));

        verify(notificacionRepository).saveAll(avisosCaptor.capture());
        assertThat(creados).isEqualTo(2);
        assertThat(avisosCaptor.getValue()).extracting(Notificacion::getUsuarioId).containsExactly(7L, 4L);
        assertThat(avisosCaptor.getValue()).allSatisfy(n -> {
            assertThat(n.getTipo()).isEqualTo(TipoNotificacion.PAGO_REGISTRADO);
            assertThat(n.getTitulo()).isEqualTo("Pago registrado");
            assertThat(n.getReservaId()).isEqualTo(10L);
            assertThat(n.getLeida()).isFalse();
        });
    }

}
