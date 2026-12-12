package cl.zaror.recintos.mapper;

import cl.zaror.recintos.dto.response.RecintoResponseDto;
import cl.zaror.recintos.model.Recinto;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RecintoMapper {

    RecintoResponseDto toDto(Recinto recinto);

    List<RecintoResponseDto> toDtoList(List<Recinto> recintos);

}
