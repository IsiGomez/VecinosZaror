package cl.zaror.usuarios.service.impl;

import cl.zaror.usuarios.dto.request.CambiarClaveRequestDto;
import cl.zaror.usuarios.dto.request.PerfilRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioCrearRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioEditarRequestDto;
import cl.zaror.usuarios.dto.response.UsuarioContactoDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.mapper.UsuarioMapper;
import cl.zaror.usuarios.model.Rol;
import cl.zaror.usuarios.model.Usuario;
import cl.zaror.usuarios.repository.RolRepository;
import cl.zaror.usuarios.repository.UsuarioRepository;
import cl.zaror.usuarios.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UsuarioImpl implements UsuarioService {

    private static final Sort ORDEN = Sort.by("apellido", "nombre");

    private final UsuarioRepository usuarioRepository;

    private final RolRepository rolRepository;

    private final PasswordEncoder passwordEncoder;

    private final UsuarioMapper usuarioMapper;

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponseDto> listar(List<String> roles, String permiso, boolean soloActivos) {
        return usuarioMapper.toDtoList(buscar(roles, permiso, soloActivos));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> idsActivos(List<String> roles, String permiso) {
        return buscar(roles, permiso, true).stream().map(Usuario::getId).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponseDto obtener(Long id) {
        return usuarioMapper.toDto(buscarPorId(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResumenDto obtenerResumen(Long id) {
        return usuarioMapper.toResumen(buscarPorId(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioContactoDto buscarContactoPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(email.trim())
                .map(usuarioMapper::toContacto)
                .orElseThrow(() -> ApiException.noEncontrado("No existe un usuario con ese correo"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResumenDto> obtenerResumenes(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return usuarioMapper.toResumenList(usuarioRepository.findAllById(ids));
    }

    @Override
    @Transactional
    public UsuarioResponseDto crear(UsuarioCrearRequestDto dto) {
        String email = normalizarEmail(dto.getEmail());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya existe un usuario con el correo " + email);
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(dto.getNombre().trim());
        usuario.setApellido(dto.getApellido().trim());
        usuario.setEmail(email);
        usuario.setTelefono(normalizarTelefono(dto.getTelefono()));
        usuario.setClaveHash(passwordEncoder.encode(dto.getClave()));
        usuario.setRol(buscarRol(dto.getRolId()));
        usuario.setActivo(true);
        usuario.setFechaCreacion(System.currentTimeMillis());

        return usuarioMapper.toDto(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponseDto editar(Long id, UsuarioEditarRequestDto dto) {
        Usuario usuario = buscarPorId(id);

        String email = normalizarEmail(dto.getEmail());
        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw ApiException.conflicto("Ya existe otro usuario con el correo " + email);
        }

        usuario.setNombre(dto.getNombre().trim());
        usuario.setApellido(dto.getApellido().trim());
        usuario.setEmail(email);
        usuario.setTelefono(normalizarTelefono(dto.getTelefono()));
        usuario.setRol(buscarRol(dto.getRolId()));
        usuario.setActivo(dto.getActivo());
        if (dto.getNuevaClave() != null && !dto.getNuevaClave().isBlank()) {
            usuario.setClaveHash(passwordEncoder.encode(dto.getNuevaClave()));
        }

        return usuarioMapper.toDto(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public UsuarioResponseDto actualizarPerfil(Long id, PerfilRequestDto dto) {
        Usuario usuario = buscarPorId(id);
        usuario.setNombre(dto.getNombre().trim());
        usuario.setApellido(dto.getApellido().trim());
        usuario.setTelefono(normalizarTelefono(dto.getTelefono()));
        return usuarioMapper.toDto(usuarioRepository.save(usuario));
    }

    @Override
    @Transactional
    public void cambiarClave(Long id, CambiarClaveRequestDto dto) {
        Usuario usuario = buscarPorId(id);
        if (!passwordEncoder.matches(dto.getClaveActual(), usuario.getClaveHash())) {
            throw ApiException.solicitudInvalida("La clave actual es incorrecta");
        }
        usuario.setClaveHash(passwordEncoder.encode(dto.getClaveNueva()));
        usuarioRepository.save(usuario);
    }

    // Auxiliares

    private List<Usuario> buscar(List<String> roles, String permiso, boolean soloActivos) {
        boolean filtraPorRol = roles != null && !roles.isEmpty();
        boolean filtraPorPermiso = permiso != null && !permiso.isBlank();

        List<Usuario> base;
        if (filtraPorPermiso) {
            base = usuarioRepository.findDistinctByRol_Permisos_Codigo(permiso.trim(), ORDEN);
        } else if (filtraPorRol) {
            base = usuarioRepository.findByRol_NombreIn(roles, ORDEN);
        } else {
            base = usuarioRepository.findAll(ORDEN);
        }

        return base.stream()
                .filter(u -> !filtraPorRol || roles.contains(u.getRol().getNombre()))
                .filter(u -> !soloActivos || Boolean.TRUE.equals(u.getActivo()))
                .toList();
    }

    private Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el usuario con id " + id));
    }

    private Rol buscarRol(Long rolId) {
        return rolRepository.findById(rolId)
                .orElseThrow(() -> ApiException.noEncontrado("No existe el rol con id " + rolId));
    }

    private static String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static String normalizarTelefono(String telefono) {
        return (telefono == null || telefono.isBlank()) ? null : telefono.trim();
    }

}
