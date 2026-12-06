package cl.zaror.usuarios.controller;

import cl.zaror.usuarios.dto.response.RolResponseDto;
import cl.zaror.usuarios.security.Permisos;
import cl.zaror.usuarios.security.RequierePermiso;
import cl.zaror.usuarios.service.RolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@Tag(name = "Roles")
public class RolController {

    private final RolService rolService;

    @GetMapping
    @Operation(summary = "Listar roles con sus permisos")
    public List<RolResponseDto> listar() {
        return rolService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un rol con sus permisos")
    public RolResponseDto obtener(@PathVariable Long id) {
        return rolService.obtener(id);
    }

    @PutMapping("/{rolId}/permisos/{permisoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequierePermiso(Permisos.ROL_PERMISO_GESTIONAR)
    @Operation(summary = "Asignar un permiso a un rol")
    public void asignarPermiso(@PathVariable Long rolId, @PathVariable Long permisoId) {
        rolService.asignarPermiso(rolId, permisoId);
    }

    @DeleteMapping("/{rolId}/permisos/{permisoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequierePermiso(Permisos.ROL_PERMISO_GESTIONAR)
    @Operation(summary = "Quitar un permiso a un rol")
    public void quitarPermiso(@PathVariable Long rolId, @PathVariable Long permisoId) {
        rolService.quitarPermiso(rolId, permisoId);
    }

}
