package cl.zaror.finanzas.controller;

import cl.zaror.finanzas.dto.request.InformeRequestDto;
import cl.zaror.finanzas.dto.request.PublicacionRequestDto;
import cl.zaror.finanzas.dto.response.InformeResponseDto;
import cl.zaror.finanzas.security.Permisos;
import cl.zaror.finanzas.security.RequierePermiso;
import cl.zaror.finanzas.security.UsuarioActual;
import cl.zaror.finanzas.service.InformeService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/informes")
@RequiredArgsConstructor
@Tag(name = "Informes")
public class InformeController {

    private final InformeService informeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequierePermiso(Permisos.INFORME_GENERAR)
    @Operation(summary = "Generar un informe",
            description = "Calcula ingresos, gastos y saldo del período y lo guarda como borrador")
    public InformeResponseDto generar(@Valid @RequestBody InformeRequestDto dto,
                                      @Parameter(hidden = true) UsuarioActual actual) {
        return informeService.generar(actual, dto);
    }

    @GetMapping
    @Operation(summary = "Listar informes",
            description = "Quien genera o publica ve todos (más recientes primero). Los demás, solo los publicados")
    public List<InformeResponseDto> listar(@Parameter(hidden = true) UsuarioActual actual) {
        return informeService.listar(actual);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener un informe")
    public InformeResponseDto obtener(@PathVariable Long id, @Parameter(hidden = true) UsuarioActual actual) {
        return informeService.obtener(actual, id);
    }

    @PutMapping("/{id}/publicacion")
    @RequierePermiso(Permisos.INFORME_PUBLICAR)
    @Operation(summary = "Publicar un informe o volverlo a borrador")
    public InformeResponseDto cambiarPublicacion(@PathVariable Long id, @Valid @RequestBody PublicacionRequestDto dto) {
        return informeService.cambiarPublicacion(id, dto.getPublicado());
    }

}
