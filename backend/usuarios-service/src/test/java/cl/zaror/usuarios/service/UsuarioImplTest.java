package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.request.CambiarClaveRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioCrearRequestDto;
import cl.zaror.usuarios.dto.response.UsuarioContactoDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.mapper.UsuarioMapper;
import cl.zaror.usuarios.model.Rol;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.RolRepository;
import cl.zaror.usuarios.repository.UsuarioRepository;
import cl.zaror.usuarios.service.impl.UsuarioImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolRepository rolRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioMapper usuarioMapper;

    @InjectMocks
    private UsuarioImpl usuarioService;

    private Rol rol;

    @BeforeEach
    void setUp() {
        rol = new Rol(2L, "VECINO", "Vecino", new HashSet<>());
    }

    @Test
    void crear_guardaClaveHasheadaYCorreoEnMinusculas() {
        UsuarioCrearRequestDto dto =
                new UsuarioCrearRequestDto("  Ana ", "Pérez", " Ana@Zaror.TEST ", "", "clave123", 2L);
        UsuarioResponseDto respuesta = new UsuarioResponseDto();

        when(usuarioRepository.existsByEmailIgnoreCase("ana@zaror.test")).thenReturn(false);
        when(rolRepository.findById(2L)).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("clave123")).thenReturn("hash-bcrypt");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarioMapper.toDto(any(Usuario.class))).thenReturn(respuesta);

        UsuarioResponseDto resultado = usuarioService.crear(dto);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertThat(resultado).isSameAs(respuesta);
        assertThat(guardado.getNombre()).isEqualTo("Ana");
        assertThat(guardado.getEmail()).isEqualTo("ana@zaror.test");
        assertThat(guardado.getTelefono()).isNull();
        assertThat(guardado.getClaveHash()).isEqualTo("hash-bcrypt");
        assertThat(guardado.getActivo()).isTrue();
        assertThat(guardado.getRol()).isSameAs(rol);
    }

    @Test
    void crear_conCorreoRepetido_lanza409() {
        UsuarioCrearRequestDto dto =
                new UsuarioCrearRequestDto("Ana", "Pérez", "ana@zaror.test", null, "clave123", 2L);
        when(usuarioRepository.existsByEmailIgnoreCase("ana@zaror.test")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.crear(dto))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void cambiarClave_conClaveActualIncorrecta_lanza400() {
        Usuario usuario = new Usuario(7L, "Ana", "Pérez", "ana@zaror.test", null, "hash", rol, true, 0L);
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala", "hash")).thenReturn(false);

        assertThatThrownBy(() -> usuarioService.cambiarClave(7L, new CambiarClaveRequestDto("mala", "nueva123")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(usuario.getClaveHash()).isEqualTo("hash");
    }

    @Test
    void cambiarClave_conClaveActualCorrecta_guardaElHashNuevo() {
        Usuario usuario = new Usuario(7L, "Ana", "Pérez", "ana@zaror.test", null, "hash", rol, true, 0L);
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("vieja123", "hash")).thenReturn(true);
        when(passwordEncoder.encode("nueva123")).thenReturn("hash-nuevo");

        usuarioService.cambiarClave(7L, new CambiarClaveRequestDto("vieja123", "nueva123"));

        assertThat(usuario.getClaveHash()).isEqualTo("hash-nuevo");
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void obtener_conIdInexistente_lanza404() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.obtener(99L))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void obtenerResumenes_sinIds_devuelveListaVaciaSinConsultar() {
        assertThat(usuarioService.obtenerResumenes(List.of())).isEmpty();
        assertThat(usuarioService.obtenerResumenes(null)).isEmpty();
        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void obtenerResumenes_conIds_usaUnaSolaConsulta() {
        Usuario usuario = new Usuario(7L, "Ana", "Pérez", "ana@zaror.test", null, "hash", rol, true, 0L);
        UsuarioResumenDto resumen = new UsuarioResumenDto(7L, "Ana", "Pérez", "VECINO");
        when(usuarioRepository.findAllById(List.of(7L))).thenReturn(List.of(usuario));
        when(usuarioMapper.toResumenList(List.of(usuario))).thenReturn(List.of(resumen));

        assertThat(usuarioService.obtenerResumenes(List.of(7L))).containsExactly(resumen);
    }

    @Test
    void buscarContactoPorEmail_devuelveElUsuarioSinImportarEspaciosNiMayusculas() {
        Usuario usuario = new Usuario(7L, "Ana", "Pérez", "ana@zaror.test", null, "hash", rol, true, 0L);
        UsuarioContactoDto contacto = new UsuarioContactoDto(7L, "Ana", "Pérez", "ana@zaror.test", true);
        when(usuarioRepository.findByEmailIgnoreCase("Ana@Zaror.test")).thenReturn(Optional.of(usuario));
        when(usuarioMapper.toContacto(usuario)).thenReturn(contacto);

        assertThat(usuarioService.buscarContactoPorEmail("  Ana@Zaror.test ")).isSameAs(contacto);
    }

    @Test
    void buscarContactoPorEmail_inexistente_lanza404() {
        when(usuarioRepository.findByEmailIgnoreCase("nadie@zaror.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> usuarioService.buscarContactoPorEmail("nadie@zaror.test"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

}
