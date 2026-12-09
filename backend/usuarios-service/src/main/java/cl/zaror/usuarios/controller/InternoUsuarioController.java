package cl.zaror.usuarios.controller;

import cl.zaror.usuarios.dto.response.UsuarioContactoDto;
import cl.zaror.usuarios.dto.response.UsuarioResumenDto;
import cl.zaror.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/usuarios")
@RequiredArgsConstructor
@Tag(name = "Interno", description = "Solo servicio a servicio")
public class InternoUsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/ids")
    @Operation(summary = "Ids de usuarios activos por rol o permiso",
            description = "Para resolver destinatarios de avisos (ejem: permiso=PAGO_REGISTRAR es Tesorería)")
    public List<Long> ids(@RequestParam(required = false) List<String> rol,
                          @RequestParam(required = false) String permiso) {
        return usuarioService.idsActivos(rol, permiso);
    }

    @GetMapping("/por-email")
    @Operation(summary = "Buscar un usuario por correo",
            description = "404 si no existe. Lo usa notificaciones-service para el aviso de 'olvidé mi clave'")
    public UsuarioContactoDto porEmail(@RequestParam String email) {
        return usuarioService.buscarContactoPorEmail(email);
    }

    @GetMapping("/{id}/resumen")
    @Operation(summary = "Nombre, apellido y rol de un usuario")
    public UsuarioResumenDto resumen(@PathVariable Long id) {
        return usuarioService.obtenerResumen(id);
    }

}
