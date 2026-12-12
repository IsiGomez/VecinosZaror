package cl.zaror.usuarios.mapper;

import cl.zaror.usuarios.dto.response.PermisoResponseDto;
import cl.zaror.usuarios.model.Permiso;
import org.mapstruct.Mapper;

import java.util.Collection;
import java.util.List;

@Mapper(componentModel = "spring")
public interface PermisoMapper {

    PermisoResponseDto toDto(Permiso permiso);

    List<PermisoResponseDto> toDtoList(Collection<Permiso> permisos);

}
