package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.InformeRequestDto;
import cl.zaror.finanzas.dto.response.InformeResponseDto;
import cl.zaror.finanzas.exception.ApiException;
import cl.zaror.finanzas.mapper.InformeMapper;
import cl.zaror.finanzas.mapper.InformeMapperImpl;
import cl.zaror.finanzas.model.InformeFinanciero;
import cl.zaror.finanzas.repository.GastoRepository;
import cl.zaror.finanzas.repository.InformeRepository;
import cl.zaror.finanzas.repository.PagoRepository;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.impl.InformeImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InformeImplTest {

    @Mock
    private InformeRepository informeRepository;

    @Mock
    private PagoRepository pagoRepository;

    @Mock
    private GastoRepository gastoRepository;

    @Spy
    private InformeMapper informeMapper = new InformeMapperImpl();

    @InjectMocks
    private InformeImpl informeService;

    private final UsuarioActual tesoreria =
            new UsuarioActual(4L, "tesoreria@zaror.test", "TESORERIA", Set.of("INFORME_GENERAR", "INFORME_VER_PUBLICADOS"));

    private final UsuarioActual directiva =
            new UsuarioActual(3L, "directiva@zaror.test", "DIRECTIVA", Set.of("INFORME_PUBLICAR", "INFORME_VER_PUBLICADOS"));

    private final UsuarioActual vecino =
            new UsuarioActual(7L, "vecino@zaror.test", "VECINO", Set.of("INFORME_VER_PUBLICADOS"));

    private final UsuarioActual sinPermisos =
            new UsuarioActual(9L, "otro@zaror.test", "OTRO", Set.of());

    private InformeFinanciero informe(long id, boolean publicado) {
        return new InformeFinanciero(id, "Informe", 1_000L, 2_000L, 100L, 40L, 60L, null, 4L, 3_000L, publicado);
    }

    @Test
    void generar_calculaIngresosGastosYSaldoDelPeriodoYQuedaComoBorrador() {
        when(pagoRepository.sumarIngresos(1_000L, 2_000L)).thenReturn(150_000L);
        when(gastoRepository.sumarGastos(1_000L, 2_000L)).thenReturn(40_000L);
        when(informeRepository.save(any(InformeFinanciero.class))).thenAnswer(inv -> inv.getArgument(0));

        InformeResponseDto respuesta = informeService.generar(tesoreria,
                new InformeRequestDto("  Informe de enero ", 1_000L, 2_000L, "  "));

        ArgumentCaptor<InformeFinanciero> captor = ArgumentCaptor.forClass(InformeFinanciero.class);
        verify(informeRepository).save(captor.capture());
        InformeFinanciero guardado = captor.getValue();

        assertThat(guardado.getTitulo()).isEqualTo("Informe de enero");
        assertThat(guardado.getTotalIngresos()).isEqualTo(150_000L);
        assertThat(guardado.getTotalGastos()).isEqualTo(40_000L);
        assertThat(guardado.getSaldo()).isEqualTo(110_000L);
        assertThat(guardado.getObservaciones()).isNull();
        assertThat(guardado.getGeneradoPorId()).isEqualTo(4L);
        assertThat(guardado.getPublicado()).isFalse();
        assertThat(respuesta.getSaldo()).isEqualTo(110_000L);
    }

    @Test
    void generar_conSaldoNegativo_loGuardaTalCual() {
        when(pagoRepository.sumarIngresos(1_000L, 2_000L)).thenReturn(10_000L);
        when(gastoRepository.sumarGastos(1_000L, 2_000L)).thenReturn(25_000L);
        when(informeRepository.save(any(InformeFinanciero.class))).thenAnswer(inv -> inv.getArgument(0));

        InformeResponseDto respuesta = informeService.generar(tesoreria, new InformeRequestDto("Informe", 1_000L, 2_000L, null));

        assertThat(respuesta.getSaldo()).isEqualTo(-15_000L);
    }

    @Test
    void generar_conTerminoAntesDelInicio_lanza400() {
        assertThatThrownBy(() -> informeService.generar(tesoreria, new InformeRequestDto("Informe", 2_000L, 1_000L, null)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(informeRepository, never()).save(any(InformeFinanciero.class));
    }

    @Test
    void listar_quienGeneraOPublica_veTodosLosInformes() {
        when(informeRepository.findAll(any(Sort.class))).thenReturn(List.of(informe(1L, false), informe(2L, true)));

        assertThat(informeService.listar(directiva)).hasSize(2);
        assertThat(informeService.listar(tesoreria)).hasSize(2);
    }

    @Test
    void listar_unVecino_veSoloLosPublicados() {
        when(informeRepository.findByPublicadoTrue(any(Sort.class))).thenReturn(List.of(informe(2L, true)));

        assertThat(informeService.listar(vecino)).extracting(InformeResponseDto::getId).containsExactly(2L);
        verify(informeRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void listar_sinPermisoParaVerInformes_lanza403() {
        assertThatThrownBy(() -> informeService.listar(sinPermisos))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void obtener_unBorradorComoVecino_esComoSiNoExistiera() {
        when(informeRepository.findById(1L)).thenReturn(Optional.of(informe(1L, false)));

        assertThatThrownBy(() -> informeService.obtener(vecino, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void obtener_unBorradorComoDirectiva_loEntrega() {
        when(informeRepository.findById(1L)).thenReturn(Optional.of(informe(1L, false)));

        assertThat(informeService.obtener(directiva, 1L).getId()).isEqualTo(1L);
    }

    @Test
    void cambiarPublicacion_publicaYDespublica() {
        InformeFinanciero borrador = informe(1L, false);
        when(informeRepository.findById(1L)).thenReturn(Optional.of(borrador));
        when(informeRepository.save(borrador)).thenReturn(borrador);

        assertThat(informeService.cambiarPublicacion(1L, true).getPublicado()).isTrue();
        assertThat(informeService.cambiarPublicacion(1L, false).getPublicado()).isFalse();
    }

}
