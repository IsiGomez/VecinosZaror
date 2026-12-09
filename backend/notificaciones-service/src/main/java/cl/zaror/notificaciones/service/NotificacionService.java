package cl.zaror.notificaciones.service;

import cl.zaror.notificaciones.dto.request.AvisoRequestDto;
import cl.zaror.notificaciones.dto.request.NotificacionInternaRequestDto;
import cl.zaror.notificaciones.dto.response.AvisoEnviadoDto;
import cl.zaror.notificaciones.dto.response.NotificacionResponseDto;
import cl.zaror.notificaciones.security.UsuarioActual;

import java.util.List;

public interface NotificacionService {

    List<NotificacionResponseDto> listarMias(UsuarioActual actual);

    long contarNoLeidas(UsuarioActual actual);

    void marcarLeida(UsuarioActual actual, Long id);

    int marcarTodasLeidas(UsuarioActual actual);

    AvisoEnviadoDto enviarAviso(UsuarioActual actual, AvisoRequestDto dto);

    int crear(NotificacionInternaRequestDto dto);

}
