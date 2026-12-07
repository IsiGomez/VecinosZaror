package cl.zaror.usuarios.controller;

import cl.zaror.usuarios.dto.request.CambiarClaveRequestDto;
import cl.zaror.usuarios.dto.request.PerfilRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioCrearRequestDto;
import cl.zaror.usuarios.dto.request.UsuarioEditarRequestDto;
import cl.zaror.usuarios.dto.response.UsuarioResponseDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;
import cl.zaror.usuarios.exception.ApiException;
import cl.zaror.usuarios.security.Permisos;
import cl.zaror.usuarios.security.RequierePermiso;
import cl.zaror.usuarios.security.UsuarioActual;
import cl.zaror.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @RequierePermiso(Permisos.USUARIO_GESTIONAR)
    @Operation(summary = "Listar usuarios",
            description = "Filtros opcionales: rol, permiso que tenga su rol y soloActivos")
    public List<UsuarioResponseDto> listar(@RequestParam(required = false) List<String> rol,
                                           @RequestParam(required = false) String permiso,
                                           @RequestParam(defaultValue = "false") boolean soloActivos) {
        return usuarioService.listar(rol, permiso, soloActivos);
    }

    @GetMapping("/ids")
    @Operation(summary = "Ids de usuarios activos por rol o permiso",
            description = "Solo devuelve ids (sin datos personales). Lo usa notificaciones-service para resolver destinatarios")
    public List<Long> ids(@RequestParam(required = false) List<String> rol,
                          @RequestParam(required = false) String permiso) {
        return usuarioService.idsActivos(rol, permiso);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un usuario", description = "Lo puede ver el propio usuario o quien administra usuarios")
    public UsuarioResponseDto obtener(@PathVariable Long id,
                                      @Parameter(hidden = true) UsuarioActual actual) {
        if (!actual.esElMismo(id) && !actual.tienePermiso(Permisos.USUARIO_GESTIONAR)) {
            throw ApiException.accesoDenegado("No puedes ver los datos de otra persona");
        }
        return usuarioService.obtener(id);
    }

    @GetMapping("/{id}/resumen")
    @Operation(summary = "Datos mínimos de un usuario", description = "Nombre, apellido y rol. Cualquier usuario autenticado")
    public UsuarioResumenDto resumen(@PathVariable Long id) {
        return usuarioService.obtenerResumen(id);
    }

    @GetMapping("/resumenes")
    @Operation(summary = "Datos mínimos de varios usuarios",
            description = "Lo usa reservas-service para armar listas sin una llamada por usuario")
    public List<UsuarioResumenDto> resumenes(@RequestParam(required = false) List<Long> ids) {
        return usuarioService.obtenerResumenes(ids);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequierePermiso(Permisos.USUARIO_GESTIONAR)
    @Operation(summary = "Crear un usuario")
    public UsuarioResponseDto crear(@Valid @RequestBody UsuarioCrearRequestDto dto) {
        return usuarioService.crear(dto);
    }

    @PutMapping("/{id}")
    @RequierePermiso(Permisos.USUARIO_GESTIONAR)
    @Operation(summary = "Editar un usuario", description = "Permite cambiar rol, activar o desactivar, y opcionalmente la clave")
    public UsuarioResponseDto editar(@PathVariable Long id, @Valid @RequestBody UsuarioEditarRequestDto dto) {
        return usuarioService.editar(id, dto);
    }

    @PutMapping("/{id}/perfil")
    @Operation(summary = "Editar mi perfil", description = "Solo el propio usuario")
    public UsuarioResponseDto actualizarPerfil(@PathVariable Long id,
                                               @Valid @RequestBody PerfilRequestDto dto,
                                               @Parameter(hidden = true) UsuarioActual actual) {
        exigirPropio(actual, id);
        return usuarioService.actualizarPerfil(id, dto);
    }

    @PutMapping("/{id}/clave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cambiar mi clave", description = "Solo el propio usuario, y debe indicar su clave actual")
    public void cambiarClave(@PathVariable Long id,
                             @Valid @RequestBody CambiarClaveRequestDto dto,
                             @Parameter(hidden = true) UsuarioActual actual) {
        exigirPropio(actual, id);
        usuarioService.cambiarClave(id, dto);
    }

    private void exigirPropio(UsuarioActual actual, Long id) {
        if (!actual.esElMismo(id)) {
            throw ApiException.accesoDenegado("Solo puedes modificar tus propios datos");
        }
    }

}
