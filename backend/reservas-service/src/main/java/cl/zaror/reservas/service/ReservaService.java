package cl.zaror.reservas.service;

import cl.zaror.reservas.dto.request.ReservaSolicitudRequestDto;
import cl.zaror.reservas.dto.response.ReservaInternaDto;
import cl.zaror.reservas.dto.response.ReservaResponseDto;
import cl.zaror.reservas.security.UsuarioActual;

import java.util.List;

public interface ReservaService {

    ReservaResponseDto solicitar(UsuarioActual actual, ReservaSolicitudRequestDto dto);

    List<ReservaResponseDto> listarTodas();

    List<ReservaResponseDto> listarDeUsuario(Long usuarioId);

    ReservaResponseDto obtener(UsuarioActual actual, Long id);

    List<ReservaResponseDto> ocupacion(Long recintoId, Long desde, Long hasta);

    ReservaResponseDto confirmar(UsuarioActual actual, Long id, String observacion);

    ReservaResponseDto rechazar(UsuarioActual actual, Long id, String observacion);

    ReservaResponseDto cancelar(UsuarioActual actual, Long id, String observacion);

    /** Para otros servicios. */
    ReservaInternaDto obtenerInterna(Long id);

    List<ReservaInternaDto> obtenerInternas(List<Long> ids);

}
