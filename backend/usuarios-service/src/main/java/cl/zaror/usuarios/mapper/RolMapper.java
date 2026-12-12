package cl.zaror.usuarios.mapper;

import cl.zaror.usuarios.dto.response.RolResponseDto;
import cl.zaror.usuarios.model.Rol;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring", uses = PermisoMapper.class)
public interface RolMapper {

    RolResponseDto toDto(Rol rol);

    List<RolResponseDto> toDtoList(List<Rol> roles);

}
