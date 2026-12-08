package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.GastoRequestDto;
import cl.zaror.finanzas.dto.response.GastoResponseDto;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.storage.ComprobanteDescarga;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface GastoService {

    GastoResponseDto registrar(UsuarioActual actual, GastoRequestDto dto);

    List<GastoResponseDto> listar();

    long totalGastos();

    GastoResponseDto adjuntarComprobante(Long gastoId, MultipartFile archivo);

    ComprobanteDescarga obtenerComprobante(Long gastoId);

}
