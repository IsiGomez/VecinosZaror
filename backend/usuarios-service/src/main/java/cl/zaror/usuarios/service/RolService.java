package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.response.PermisoResponseDto;
import cl.zaror.usuarios.dto.response.RolResponseDto;

import java.util.List;

public interface RolService {

    List<RolResponseDto> listar();

    RolResponseDto obtener(Long id);

    List<PermisoResponseDto> listarPermisos();

    void asignarPermiso(Long rolId, Long permisoId);

    void quitarPermiso(Long rolId, Long permisoId);

}
