package cl.zaror.recintos.controller;

import cl.zaror.recintos.dto.request.RecintoRequestDto;
import cl.zaror.recintos.dto.response.RecintoResponseDto;
import cl.zaror.recintos.security.Permisos;
import cl.zaror.recintos.security.RequierePermiso;
import cl.zaror.recintos.service.RecintoService;
import io.swagger.v3.oas.annotations.Operation;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recintos")
@RequiredArgsConstructor
@Tag(name = "Recintos")
public class RecintoController {

    private final RecintoService recintoService;

    @GetMapping
    @Operation(summary = "Listar recintos", description = "Incluye los inactivos. Cualquier usuario autenticado")
    public List<RecintoResponseDto> listar() {
        return recintoService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un recinto", description = "Cualquier usuario autenticado. Lo usa reservas-service")
    public RecintoResponseDto obtener(@PathVariable Long id) {
        return recintoService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequierePermiso(Permisos.RECINTO_GESTIONAR)
    @Operation(summary = "Crear un recinto", description = "Responde 409 si el nombre ya existe")
    public RecintoResponseDto crear(@Valid @RequestBody RecintoRequestDto dto) {
        return recintoService.crear(dto);
    }

    @PutMapping("/{id}")
    @RequierePermiso(Permisos.RECINTO_GESTIONAR)
    @Operation(summary = "Editar un recinto", description = "Para darlo de baja se edita con activo=false. Responde 409 si el nombre ya existe")
    public RecintoResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody RecintoRequestDto dto) {
        return recintoService.actualizar(id, dto);
    }

}