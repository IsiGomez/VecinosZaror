package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.InformeRequestDto;
import cl.zaror.finanzas.dto.response.InformeResponseDto;
import cl.zaror.finanzas.security.UsuarioActual;

import java.util.List;

public interface InformeService {

    InformeResponseDto generar(UsuarioActual actual, InformeRequestDto dto);

    List<InformeResponseDto> listar(UsuarioActual actual);

    InformeResponseDto obtener(UsuarioActual actual, Long id);

    InformeResponseDto cambiarPublicacion(Long id, boolean publicado);

}
