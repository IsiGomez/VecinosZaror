package cl.zaror.recintos.service;

import cl.zaror.recintos.dto.request.RecintoRequestDto;
import cl.zaror.recintos.dto.response.RecintoResponseDto;

import java.util.List;

public interface RecintoService {

    /** Todos los recintos (activos e inactivos) ordenados por nombre. La app filtra los activos. */
    List<RecintoResponseDto> listar();

    RecintoResponseDto obtener(Long id);

    RecintoResponseDto crear(RecintoRequestDto dto);

    RecintoResponseDto actualizar(Long id, RecintoRequestDto dto);

}
