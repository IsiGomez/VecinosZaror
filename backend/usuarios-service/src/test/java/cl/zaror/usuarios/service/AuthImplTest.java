package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.request.LoginRequestDto;
import cl.zaror.usuarios.dto.response.LoginResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.mapper.UsuarioMapper;
import cl.zaror.usuarios.model.Permiso;
import cl.zaror.usuarios.model.Rol;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.UsuarioRepository;
import cl.zaror.usuarios.service.impl.AuthImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthImplTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private UsuarioMapper usuarioMapper;

    @InjectMocks
    private AuthImpl authService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        Permiso permiso = new Permiso(1L, "RESERVA_SOLICITAR", "Solicitar", "RESERVAS");
        Rol rol = new Rol(2L, "VECINO", "Vecino", new HashSet<>(Set.of(permiso)));
        usuario = new Usuario(7L, "Vecina", "Demo", "vecino@zaror.test", null, "hash", rol, true, 0L);
    }

    @Test
    void login_conCredencialesValidas_entregaTokenYPermisos() {
        UsuarioResponseDto usuarioDto = new UsuarioResponseDto();
        when(usuarioRepository.findByEmailIgnoreCase("vecino@zaror.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("demo1234", "hash")).thenReturn(true);
        when(jwtService.generar(usuario, List.of("RESERVA_SOLICITAR"))).thenReturn("token-abc");
        when(jwtService.getExpiracionMs()).thenReturn(1000L);
        when(usuarioMapper.toDto(usuario)).thenReturn(usuarioDto);

        LoginResponseDto respuesta = authService.login(new LoginRequestDto("vecino@zaror.test", "demo1234"));

        assertThat(respuesta.getToken()).isEqualTo("token-abc");
        assertThat(respuesta.getTipo()).isEqualTo("Bearer");
        assertThat(respuesta.getPermisos()).containsExactly("RESERVA_SOLICITAR");
        assertThat(respuesta.getUsuario()).isSameAs(usuarioDto);
    }

    @Test
    void login_conClaveIncorrecta_lanza401SinEmitirToken() {
        when(usuarioRepository.findByEmailIgnoreCase("vecino@zaror.test")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("mala", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("vecino@zaror.test", "mala")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(jwtService);
    }

    @Test
    void login_conUsuarioInactivo_lanza401() {
        usuario.setActivo(false);
        when(usuarioRepository.findByEmailIgnoreCase("vecino@zaror.test")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("vecino@zaror.test", "demo1234")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(jwtService);
    }

    @Test
    void login_conCorreoInexistente_lanza401() {
        when(usuarioRepository.findByEmailIgnoreCase("nadie@zaror.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequestDto("nadie@zaror.test", "demo1234")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

}
