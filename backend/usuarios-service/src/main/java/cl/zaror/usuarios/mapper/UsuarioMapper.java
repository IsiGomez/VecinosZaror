package cl.zaror.usuarios.mapper;

import cl.zaror.usuarios.dto.response.UsuarioContactoDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;
import cl.zaror.usuarios.model.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {

    @Mapping(target = "rolId", source = "rol.id")
    @Mapping(target = "rolNombre", source = "rol.nombre")
    UsuarioResponseDto toDto(Usuario usuario);

    List<UsuarioResponseDto> toDtoList(List<Usuario> usuarios);

    @Mapping(target = "rolNombre", source = "rol.nombre")
    UsuarioResumenDto toResumen(Usuario usuario);

    List<UsuarioResumenDto> toResumenList(List<Usuario> usuarios);

    UsuarioContactoDto toContacto(Usuario usuario);

}
