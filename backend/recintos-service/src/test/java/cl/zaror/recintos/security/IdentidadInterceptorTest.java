package cl.zaror.recintos.security;

import cl.zaror.recintos.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IdentidadInterceptorTest {

    /** Controlador de mentira con un endpoint protegido y uno libre. */
    static class ControladorFalso {

        @RequierePermiso(Permisos.RECINTO_GESTIONAR)
        public void protegido() {
        }

        public void libre() {
        }

    }

    private final IdentidadInterceptor interceptor = new IdentidadInterceptor();

    private final MockHttpServletResponse response = new MockHttpServletResponse();

    private HandlerMethod metodo(String nombre) throws NoSuchMethodException {
        return new HandlerMethod(new ControladorFalso(), ControladorFalso.class.getMethod(nombre));
    }

    @Test
    void sinHeaderDeIdentidad_lanza401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        HandlerMethod libre = metodo("libre");

        assertThatThrownBy(() -> interceptor.preHandle(request, response, libre))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void conIdentidadSinElPermisoRequerido_lanza403() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-User-Id", "5");
        request.addHeader("X-User-Permisos", "RESERVA_SOLICITAR,RESERVA_VER_PROPIAS");
        HandlerMethod protegido = metodo("protegido");

        assertThatThrownBy(() -> interceptor.preHandle(request, response, protegido))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void conElPermisoRequerido_dejaPasarYGuardaLaIdentidad() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-User-Id", "5");
        request.addHeader("X-User-Name", "directiva@zaror.test");
        request.addHeader("X-User-Rol", "DIRECTIVA");
        request.addHeader("X-User-Permisos", "RESERVA_VER_TODAS, RECINTO_GESTIONAR");

        boolean sigue = interceptor.preHandle(request, response, metodo("protegido"));

        UsuarioActual actual = (UsuarioActual) request.getAttribute(IdentidadInterceptor.ATRIBUTO);
        assertThat(sigue).isTrue();
        assertThat(actual.id()).isEqualTo(5L);
        assertThat(actual.rol()).isEqualTo("DIRECTIVA");
        assertThat(actual.tienePermiso("RECINTO_GESTIONAR")).isTrue();
    }

    @Test
    void conIdNoNumerico_lanza401() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-User-Id", "abc");
        HandlerMethod libre = metodo("libre");

        assertThatThrownBy(() -> interceptor.preHandle(request, response, libre))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

}
