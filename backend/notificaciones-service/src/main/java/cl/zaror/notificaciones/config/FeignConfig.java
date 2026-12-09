package cl.zaror.notificaciones.config;

import feign.RequestInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Configuration
public class FeignConfig {

    private static final List<String> HEADERS_DE_IDENTIDAD =
            List.of("X-User-Id", "X-User-Name", "X-User-Rol", "X-User-Permisos");

    @Bean
    public RequestInterceptor headersIdentidadInterceptor() {
        return template -> {
            if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();
            for (String header : HEADERS_DE_IDENTIDAD) {
                String valor = request.getHeader(header);
                if (valor != null) {
                    template.header(header, valor);
                }
            }
        };
    }

}
