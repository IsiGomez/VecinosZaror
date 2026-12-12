package cl.zaror.usuarios.service.impl;

import cl.zaror.usuarios.dto.response.PermisoResponseDto;
import cl.zaror.usuarios.dto.response.RolResponseDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.mapper.PermisoMapper;
import cl.zaror.usuarios.mapper.RolMapper;
import cl.zaror.usuarios.model.Permiso;
import cl.zaror.usuarios.model.Rol;
import cl.zaror.usuarios.repository.PermisoRepository;
import cl.zaror.usuarios.repository.RolRepository;
import cl.zaror.usuarios.service.RolService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RolImpl implements RolService {

    private static final Comparator<PermisoResponseDto> ORDEN_PERMISOS =
            Comparator.comparing(PermisoResponseDto::getModulo).thenComparing(PermisoResponseDto::getCodigo);

    private final RolRepository rolRepository;

    private final PermisoRepository permisoRepository;

    private final RolMapper rolMapper;

    private final PermisoMapper permisoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<RolResponseDto> listar() {
        List<RolResponseDto> roles = rolMapper.toDtoList(rolRepository.findAll(Sort.by("id")));
        roles.forEach(r -> r.getPermisos().sort(ORDEN_PERMISOS));
        return roles;
    }

    @Override
    @Transactional(readOnly = true)
    public RolResponseDto obtener(Long id) {
        RolResponseDto rol = rolMapper.toDto(buscarRol(id));
        rol.getPermisos().sort(ORDEN_PERMISOS);
        return rol;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PermisoResponseDto> listarPermisos() {
        List<PermisoResponseDto> permisos = permisoMapper.toDtoList(permisoRepository.findAll());
        permisos.sort(ORDEN_PERMISOS);
        return permisos;
    }

    @Override
    @Transactional
    public void asignarPermiso(Long rolId, Long permisoId) {
        Rol rol = buscarRol(rolId);
        Permiso permiso = buscarPermiso(permisoId);
        rol.getPermisos().add(permiso);
        rolRepository.save(rol);
    }

    @Override
    @Transactional
    public void quitarPermiso(Long rolId, Long permisoId) {
        Rol rol = buscarRol(rolId);
        buscarPermiso(permisoId);
        rol.getPermisos().removeIf(p -> p.getId().equals(permisoId));
        rolRepository.save(rol);
    }

    private Rol buscarRol(Long id) {
        return rolRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el rol con id " + id));
    }

    private Permiso buscarPermiso(Long id) {
        return permisoRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el permiso con id " + id));
    }

}
