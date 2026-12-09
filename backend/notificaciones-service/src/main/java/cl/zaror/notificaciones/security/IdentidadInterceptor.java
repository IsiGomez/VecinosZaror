package cl.zaror.notificaciones.security;

import cl.zaror.notificaciones.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lee la identidad que dejó el gateway (X-User-Id, X-User-Name, X-User-Rol, X-User-Permisos),
 * la deja disponible para los controladores y aplica @RequierePermiso.
 */
@Component
public class IdentidadInterceptor implements HandlerInterceptor {

    public static final String ATRIBUTO = "usuarioActual";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String idHeader = request.getHeader("X-User-Id");
        if (idHeader == null || idHeader.isBlank()) {
            throw ApiException.noAutenticado();
        }

        Long id;
        try {
            id = Long.valueOf(idHeader.trim());
        } catch (NumberFormatException e) {
            throw ApiException.noAutenticado();
        }

        UsuarioActual actual = new UsuarioActual(
                id,
                request.getHeader("X-User-Name"),
                request.getHeader("X-User-Rol"),
                parsePermisos(request.getHeader("X-User-Permisos")));
        request.setAttribute(ATRIBUTO, actual);

        if (handler instanceof HandlerMethod metodo) {
            RequierePermiso requiere = metodo.getMethodAnnotation(RequierePermiso.class);
            if (requiere != null && !actual.tienePermiso(requiere.value())) {
                throw ApiException.accesoDenegado("No tienes permiso para realizar esta acción");
            }
        }
        return true;
    }

    private static Set<String> parsePermisos(String header) {
        if (header == null || header.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(header.split(","))
                .map(String::trim)
                .filter(p -> !p.isEmpty())
                .collect(Collectors.toSet());
    }

}
