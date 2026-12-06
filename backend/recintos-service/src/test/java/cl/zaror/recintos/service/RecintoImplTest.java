package cl.zaror.recintos.service;

import cl.zaror.recintos.dto.request.RecintoRequestDto;
import cl.zaror.recintos.dto.response.RecintoResponseDto;
import cl.zaror.recintos.exception.ApiException;
import cl.zaror.recintos.mapper.RecintoMapper;
import cl.zaror.recintos.model.Recinto;
import cl.zaror.recintos.repository.RecintoRepository;
import cl.zaror.recintos.service.impl.RecintoImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecintoImplTest {

    @Mock
    private RecintoRepository recintoRepository;

    @Mock
    private RecintoMapper recintoMapper;

    @InjectMocks
    private RecintoImpl recintoService;

    @Test
    void crear_recortaElNombreYDejaActivoPorDefecto() {
        RecintoRequestDto dto = new RecintoRequestDto(null, "  Quincho ", null, 30, 20000L, null);
        RecintoResponseDto respuesta = new RecintoResponseDto();

        when(recintoRepository.existsByNombreIgnoreCase("Quincho")).thenReturn(false);
        when(recintoRepository.save(any(Recinto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(recintoMapper.toDto(any(Recinto.class))).thenReturn(respuesta);

        RecintoResponseDto resultado = recintoService.crear(dto);

        ArgumentCaptor<Recinto> captor = ArgumentCaptor.forClass(Recinto.class);
        verify(recintoRepository).save(captor.capture());
        Recinto guardado = captor.getValue();

        assertThat(resultado).isSameAs(respuesta);
        assertThat(guardado.getId()).isNull();
        assertThat(guardado.getNombre()).isEqualTo("Quincho");
        assertThat(guardado.getDescripcion()).isEmpty();
        assertThat(guardado.getActivo()).isTrue();
    }

    @Test
    void crear_conNombreRepetido_lanza409() {
        RecintoRequestDto dto = new RecintoRequestDto(null, "Patio Techado", "x", 50, 25000L, true);
        when(recintoRepository.existsByNombreIgnoreCase("Patio Techado")).thenReturn(true);

        assertThatThrownBy(() -> recintoService.crear(dto))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(recintoRepository, never()).save(any(Recinto.class));
    }

    @Test
    void actualizar_sinIndicarActivo_mantieneElValorActual() {
        Recinto existente = new Recinto(3L, "Patio Techado", "viejo", 50, 25000L, false);
        RecintoRequestDto dto = new RecintoRequestDto(3L, "Patio Techado", "nuevo", 60, 30000L, null);

        when(recintoRepository.findById(3L)).thenReturn(Optional.of(existente));
        when(recintoRepository.existsByNombreIgnoreCaseAndIdNot("Patio Techado", 3L)).thenReturn(false);
        when(recintoRepository.save(existente)).thenReturn(existente);
        when(recintoMapper.toDto(existente)).thenReturn(new RecintoResponseDto());

        recintoService.actualizar(3L, dto);

        assertThat(existente.getDescripcion()).isEqualTo("nuevo");
        assertThat(existente.getCapacidadPersonas()).isEqualTo(60);
        assertThat(existente.getTarifaBase()).isEqualTo(30000L);
        assertThat(existente.getActivo()).isFalse();
    }

    @Test
    void actualizar_conNombreDeOtroRecinto_lanza409() {
        Recinto existente = new Recinto(3L, "Patio Techado", "x", 50, 25000L, true);
        RecintoRequestDto dto = new RecintoRequestDto(3L, "Salón Multiuso", "x", 50, 25000L, true);

        when(recintoRepository.findById(3L)).thenReturn(Optional.of(existente));
        when(recintoRepository.existsByNombreIgnoreCaseAndIdNot("Salón Multiuso", 3L)).thenReturn(true);

        assertThatThrownBy(() -> recintoService.actualizar(3L, dto))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(recintoRepository, never()).save(any(Recinto.class));
    }

    @Test
    void obtener_conIdInexistente_lanza404() {
        when(recintoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> recintoService.obtener(99L))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

}
