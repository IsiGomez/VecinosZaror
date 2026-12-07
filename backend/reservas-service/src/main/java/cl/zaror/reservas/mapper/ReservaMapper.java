package cl.zaror.reservas.mapper;

import cl.zaror.reservas.dto.response.ReservaInternaDto;
import cl.zaror.reservas.dto.response.ReservaResponseDto;
import cl.zaror.reservas.model.Reserva;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ReservaMapper {

    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "recinto", ignore = true)
    ReservaResponseDto toDto(Reserva reserva);

    ReservaInternaDto toInternaDto(Reserva reserva);

}
