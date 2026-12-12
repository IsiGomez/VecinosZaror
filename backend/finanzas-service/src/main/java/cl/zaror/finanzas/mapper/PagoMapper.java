package cl.zaror.finanzas.mapper;

import cl.zaror.finanzas.dto.response.PagoResponseDto;
import cl.zaror.finanzas.model.Pago;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PagoMapper {

    @Mapping(target = "tieneComprobante", expression = "java(pago.getComprobanteArchivo() != null)")
    PagoResponseDto toDto(Pago pago);

    List<PagoResponseDto> toDtoList(List<Pago> pagos);

}
