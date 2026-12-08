package cl.zaror.finanzas.mapper;

import cl.zaror.finanzas.dto.response.InformeResponseDto;
import cl.zaror.finanzas.model.InformeFinanciero;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface InformeMapper {

    InformeResponseDto toDto(InformeFinanciero informe);

    List<InformeResponseDto> toDtoList(List<InformeFinanciero> informes);

}
