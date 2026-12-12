package cl.zaror.notificaciones.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Error de negocio con el código HTTP que corresponde. Lo traduce ApiExceptionHandler. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    private final String titulo;

    public ApiException(HttpStatus status, String titulo, String mensaje) {
        super(mensaje);
        this.status = status;
        this.titulo = titulo;
    }

    public static ApiException noAutenticado() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "No autenticado", "Falta la identidad del usuario");
    }

    public static ApiException accesoDenegado(String mensaje) {
        return new ApiException(HttpStatus.FORBIDDEN, "Acceso denegado", mensaje);
    }

    public static ApiException noEncontrado(String mensaje) {
        return new ApiException(HttpStatus.NOT_FOUND, "Recurso no encontrado", mensaje);
    }

    public static ApiException conflicto(String mensaje) {
        return new ApiException(HttpStatus.CONFLICT, "Conflicto", mensaje);
    }

    public static ApiException solicitudInvalida(String mensaje) {
        return new ApiException(HttpStatus.BAD_REQUEST, "Solicitud inválida", mensaje);
    }

    public static ApiException reglaDeNegocio(String mensaje) {
        return new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "Regla de negocio", mensaje);
    }

    public static ApiException servicioNoDisponible(String mensaje) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible", mensaje);
    }

}
