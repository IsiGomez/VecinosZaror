package cl.zaror.finanzas.mapper;

import cl.zaror.finanzas.dto.response.GastoResponseDto;
import cl.zaror.finanzas.model.Gasto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface GastoMapper {

    @Mapping(target = "tieneComprobante", expression = "java(gasto.getComprobanteArchivo() != null)")
    GastoResponseDto toDto(Gasto gasto);

    List<GastoResponseDto> toDtoList(List<Gasto> gastos);

}
