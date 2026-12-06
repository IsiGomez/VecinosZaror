package cl.zaror.usuarios.service;

import cl.zaror.usuarios.model.Permiso;
import cl.zaror.usuarios.model.Rol;
import cl.zaror.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRETO =
            Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private JwtService jwtService;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRETO, 60_000L);

        Permiso permiso = new Permiso(1L, "RESERVA_SOLICITAR", "Solicitar", "RESERVAS");
        Rol rol = new Rol(2L, "VECINO", "Vecino", new HashSet<>(Set.of(permiso)));
        usuario = new Usuario(7L, "Vecina", "Demo", "vecino@zaror.test", null, "hash", rol, true, 0L);
    }

    @Test
    void generar_incluyeLosDatosQueNecesitaElGateway() {
        String token = jwtService.generar(usuario, List.of("RESERVA_SOLICITAR"));

        Claims claims = jwtService.leer(token);

        assertThat(claims.getSubject()).isEqualTo("vecino@zaror.test");
        assertThat(((Number) claims.get("userId")).longValue()).isEqualTo(7L);
        assertThat(claims.get("rol")).isEqualTo("VECINO");
        assertThat(claims.get("permisos"))
                .asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly("RESERVA_SOLICITAR");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }

}
