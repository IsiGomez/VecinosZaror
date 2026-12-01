package cl.zaror.recintos.controller;

import cl.zaror.recintos.model.Recinto;
import cl.zaror.recintos.service.RecintoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recintos")
@RequiredArgsConstructor
public class RecintoController {

    private final RecintoService service;

    @GetMapping
    public List<Recinto> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public Recinto obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Recinto crear(@Valid @RequestBody Recinto recinto) {
        return service.crear(recinto);
    }

    @PutMapping("/{id}")
    public Recinto actualizar(@PathVariable Long id, @Valid @RequestBody Recinto recinto) {
        return service.actualizar(id, recinto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        service.eliminar(id);
    }
}