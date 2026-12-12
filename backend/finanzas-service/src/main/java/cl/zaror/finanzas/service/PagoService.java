package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.PagoRequestDto;
import cl.zaror.finanzas.dto.response.PagoResponseDto;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.storage.ComprobanteDescarga;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PagoService {

    PagoResponseDto registrar(UsuarioActual actual, PagoRequestDto dto);

    List<PagoResponseDto> listar();

    /** Pagos de una reserva. */
    List<PagoResponseDto> listarDeReserva(UsuarioActual actual, Long reservaId);

    long totalIngresos();

    PagoResponseDto adjuntarComprobante(Long pagoId, MultipartFile archivo);

    ComprobanteDescarga obtenerComprobante(Long pagoId);

}
