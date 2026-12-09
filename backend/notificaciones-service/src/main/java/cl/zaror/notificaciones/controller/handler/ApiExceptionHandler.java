package cl.zaror.notificaciones.controller.handler;

import cl.zaror.notificaciones.dto.response.ExceptionDto;
import cl.zaror.notificaciones.exception.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ExceptionDto> handleApi(ApiException ex) {
        return ResponseEntity.status(ex.getStatus()).body(new ExceptionDto(ex.getTitulo(), ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<List<ExceptionDto>> handleValidacion(MethodArgumentNotValidException ex) {
        List<ExceptionDto> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> new ExceptionDto(e.getField(), e.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(errores);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ExceptionDto> handleCuerpoInvalido(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest()
                .body(new ExceptionDto("Solicitud inválida", "El cuerpo de la solicitud no es un JSON válido"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionDto> handleIntegridad(DataIntegrityViolationException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ExceptionDto("Conflicto", "El dato ya existe o está en uso"));
    }

    @ExceptionHandler({PessimisticLockingFailureException.class, OptimisticLockingFailureException.class})
    public ResponseEntity<ExceptionDto> handleConcurrencia(Exception ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ExceptionDto("Conflicto", "Otra persona modificó o tomó esto al mismo tiempo. Actualiza e intenta de nuevo"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ExceptionDto> handleGeneral(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            return ResponseEntity.status(errorResponse.getStatusCode())
                    .body(new ExceptionDto("Error en la solicitud", ex.getMessage()));
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ExceptionDto("Error interno", "Ocurrió un error inesperado"));
    }

}
