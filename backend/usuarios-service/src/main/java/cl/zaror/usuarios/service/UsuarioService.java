package cl.zaror.usuarios.service;

import cl.zaror.usuarios.dto.request.CambiarClaveRequestDto;
import cl.zaror.usuarios.dto.request.PerfilRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioCrearRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioEditarRequestDto;
import cl.zaror.usuarios.dto.response.UsuarioContactoDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;

import java.util.List;

public interface UsuarioService {

    List<UsuarioResponseDto> listar(List<String> roles, String permiso, boolean soloActivos);

    /** Ids de los usuarios activos con alguno de los roles y/o con el permiso (para enviar avisos). */
    List<Long> idsActivos(List<String> roles, String permiso);

    UsuarioResponseDto obtener(Long id);

    UsuarioResumenDto obtenerResumen(Long id);

    UsuarioContactoDto buscarContactoPorEmail(String email);

    List<UsuarioResumenDto> obtenerResumenes(List<Long> ids);

    UsuarioResponseDto crear(UsuarioCrearRequestDto dto);

    UsuarioResponseDto editar(Long id, UsuarioEditarRequestDto dto);

    UsuarioResponseDto actualizarPerfil(Long id, PerfilRequestDto dto);

    void cambiarClave(Long id, CambiarClaveRequestDto dto);

}
