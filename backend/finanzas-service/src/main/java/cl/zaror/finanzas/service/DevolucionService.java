package cl.zaror.finanzas.service;

import cl.zaror.finanzas.dto.request.DevolverPagosRequestDto;

public interface DevolucionService {

    void devolverPagosDeReserva(DevolverPagosRequestDto dto);

}
