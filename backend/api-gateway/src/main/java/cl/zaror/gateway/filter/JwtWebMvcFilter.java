package cl.zaror.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import javax.crypto.SecretKey;
import java.util.Collection;
import java.util.stream.Collectors;

@Component
public class JwtWebMvcFilter implements HandlerFilterFunction<ServerResponse, ServerResponse> {

    private static final Logger logger = LoggerFactory.getLogger(JwtWebMvcFilter.class);

    private static final String BEARER = "Bearer ";
    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_USER_NAME = "X-User-Name";
    private static final String HEADER_USER_ROL = "X-User-Rol";
    private static final String HEADER_USER_PERMISOS = "X-User-Permisos";

    @Value("${app.jwt.secret}")
    private String secretKey;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretKey));
    }

    @Override
    public ServerResponse filter(ServerRequest request, HandlerFunction<ServerResponse> next) throws Exception {
        String path = request.path();
        String authHeader = request.headers().firstHeader(HttpHeaders.AUTHORIZATION);

        if (authHeader == null || !authHeader.startsWith(BEARER)) {
            logger.warn("Token ausente o con formato inválido en: {}", path);
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(authHeader.substring(BEARER.length()))
                    .getPayload();

            String userName = valueOrEmpty(claims.getSubject());
            String userId = valueOrEmpty(claims.get("userId"));
            String rol = valueOrEmpty(claims.get("rol"));
            String permisos = permisosComoTexto(claims.get("permisos"));

            logger.info("Token válido para {} (usuario: {}, rol: {})", path, userName, rol);

            ServerRequest conIdentidad = ServerRequest.from(request)
                    .headers(headers -> {
                        headers.set(HEADER_USER_NAME, userName);
                        headers.set(HEADER_USER_ID, userId);
                        headers.set(HEADER_USER_ROL, rol);
                        headers.set(HEADER_USER_PERMISOS, permisos);
                    })
                    .build();

            return next.handle(conIdentidad);
        } catch (Exception e) {
            logger.warn("Token inválido para {}: {}", path, e.getMessage());
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    private static String permisosComoTexto(Object claim) {
        if (claim instanceof Collection<?> permisos) {
            return permisos.stream().map(String::valueOf).collect(Collectors.joining(","));
        }
        return valueOrEmpty(claim);
    }

    private static String valueOrEmpty(Object value) {
        return value == null ? "" : value.toString();
    }

}
