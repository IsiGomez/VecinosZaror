package cl.zaror.usuarios.controller;

import cl.zaror.usuarios.dto.response.PermisoResponseDto;
import cl.zaror.usuarios.service.RolService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/permisos")
@RequiredArgsConstructor
@Tag(name = "Permisos")
public class PermisoController {

    private final RolService rolService;

    @GetMapping
    @Operation(summary = "Listar todos los permisos del sistema")
    public List<PermisoResponseDto> listar() {
        return rolService.listarPermisos();
    }

}
