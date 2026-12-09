package cl.zaror.notificaciones.mapper;

import cl.zaror.notificaciones.dto.response.NotificacionResponseDto;
import cl.zaror.notificaciones.model.Notificacion;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface NotificacionMapper {

    NotificacionResponseDto toDto(Notificacion notificacion);

    List<NotificacionResponseDto> toDtoList(List<Notificacion> notificaciones);

}
