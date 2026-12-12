package cl.zaror.notificaciones.service;

import cl.zaror.notificaciones.dto.remote.UsuarioContactoRemotoDto;
import cl.zaror.notificaciones.exception.ApiException;
import cl.zaror.notificaciones.integration.UsuariosIntegracion;
import cl.zaror.notificaciones.model.Notificacion;
import cl.zaror.notificaciones.model.TipoNotificacion;
import cl.zaror.notificaciones.repository.NotificacionRepository;
import cl.zaror.notificaciones.service.impl.RecuperacionClaveImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecuperacionClaveImplTest {

    private static final String TITULO = "Solicitud de nueva contraseña";

    @Mock
    private UsuariosIntegracion usuarios;

    @Mock
    private NotificacionRepository notificacionRepository;

    @Captor
    private ArgumentCaptor<List<Notificacion>> avisosCaptor;

    @InjectMocks
    private RecuperacionClaveImpl recuperacionService;

    private UsuarioContactoRemotoDto vecina(boolean activo) {
        return new UsuarioContactoRemotoDto(7L, "Vecina", "Demo", "vecino@zaror.test", activo);
    }

    @Test
    void solicitar_avisaALosAdministradoresConElMismoTextoQueLaApp() {
        when(usuarios.buscarPorEmail("vecino@zaror.test")).thenReturn(Optional.of(vecina(true)));
        when(usuarios.idsConPermiso("USUARIO_GESTIONAR")).thenReturn(List.of(3L, 4L));

        recuperacionService.solicitar("vecino@zaror.test");

        verify(notificacionRepository).saveAll(avisosCaptor.capture());
        assertThat(avisosCaptor.getValue()).extracting(Notificacion::getUsuarioId).containsExactly(3L, 4L);
        assertThat(avisosCaptor.getValue()).allSatisfy(n -> {
            assertThat(n.getTipo()).isEqualTo(TipoNotificacion.GENERAL);
            assertThat(n.getTitulo()).isEqualTo(TITULO);
            assertThat(n.getMensaje()).isEqualTo(
                    "Vecina Demo (vecino@zaror.test) pidió una contraseña nueva. Asígnale una desde Gestión → Usuarios.");
            assertThat(n.getLeida()).isFalse();
        });
    }

    @Test
    void solicitar_conEspaciosEnElCorreo_loBuscaSinEllos() {
        when(usuarios.buscarPorEmail("vecino@zaror.test")).thenReturn(Optional.empty());

        recuperacionService.solicitar("  vecino@zaror.test ");

        verify(usuarios).buscarPorEmail("vecino@zaror.test");
    }

    @Test
    void solicitar_conUnCorreoQueNoExiste_noHaceNada() {
        when(usuarios.buscarPorEmail("nadie@zaror.test")).thenReturn(Optional.empty());

        recuperacionService.solicitar("nadie@zaror.test");

        verifyNoInteractions(notificacionRepository);
    }

    @Test
    void solicitar_conUnUsuarioInactivo_noAvisaANadie() {
        when(usuarios.buscarPorEmail("vecino@zaror.test")).thenReturn(Optional.of(vecina(false)));

        recuperacionService.solicitar("vecino@zaror.test");

        verify(usuarios, never()).idsConPermiso(anyString());
        verifyNoInteractions(notificacionRepository);
    }

    @Test
    void solicitar_siElUnicoAdministradorEsLaMismaPersona_noAvisaANadie() {
        when(usuarios.buscarPorEmail("vecino@zaror.test")).thenReturn(Optional.of(vecina(true)));
        when(usuarios.idsConPermiso("USUARIO_GESTIONAR")).thenReturn(List.of(7L));

        recuperacionService.solicitar("vecino@zaror.test");

        verifyNoInteractions(notificacionRepository);
    }

    @Test
    void solicitar_noRepiteElAvisoSiYaSeEnvioHaceInstantes() {
        when(usuarios.buscarPorEmail("vecino@zaror.test")).thenReturn(Optional.of(vecina(true)));
        when(usuarios.idsConPermiso("USUARIO_GESTIONAR")).thenReturn(List.of(3L, 4L));
        when(notificacionRepository.existsByUsuarioIdAndTituloAndMensajeAndFechaCreacionGreaterThan(
                eq(3L), eq(TITULO), anyString(), anyLong())).thenReturn(true);

        recuperacionService.solicitar("vecino@zaror.test");

        verify(notificacionRepository).saveAll(avisosCaptor.capture());
        assertThat(avisosCaptor.getValue()).extracting(Notificacion::getUsuarioId).containsExactly(4L);
    }

    @Test
    void solicitar_siUsuariosFalla_noLanzaErrorParaNoDelatarNada() {
        when(usuarios.buscarPorEmail("vecino@zaror.test"))
                .thenThrow(ApiException.servicioNoDisponible("usuarios caído"));

        assertThatCode(() -> recuperacionService.solicitar("vecino@zaror.test")).doesNotThrowAnyException();
        verify(notificacionRepository, never()).saveAll(any());
    }

}
