package cl.zaror.recintos.service;

import cl.zaror.recintos.model.Recinto;
import cl.zaror.recintos.repository.RecintoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecintoService {

    private final RecintoRepository repository;

    public List<Recinto> listar() {
        return repository.findAll(Sort.by("nombre"));
    }

    public Recinto obtener(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recinto no encontrado"));
    }

    public Recinto crear(Recinto datos) {
        String nombre = datos.getNombre().trim();
        if (repository.findByNombreIgnoreCase(nombre).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un recinto con ese nombre");
        }
        datos.setId(null);               // el id lo genera la BD
        datos.setNombre(nombre);
        if (datos.getDescripcion() == null) datos.setDescripcion("");
        if (datos.getActivo() == null) datos.setActivo(true);
        return repository.save(datos);
    }

    public Recinto actualizar(Long id, Recinto datos) {
        Recinto actual = obtener(id);
        String nombre = datos.getNombre().trim();
        repository.findByNombreIgnoreCase(nombre)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un recinto con ese nombre");
                });
        actual.setNombre(nombre);
        actual.setDescripcion(datos.getDescripcion() == null ? "" : datos.getDescripcion());
        actual.setCapacidadPersonas(datos.getCapacidadPersonas());
        actual.setTarifaBase(datos.getTarifaBase());
        actual.setActivo(datos.getActivo() == null ? actual.getActivo() : datos.getActivo());
        return repository.save(actual);
    }

    public void eliminar(Long id) {
        obtener(id);
        repository.deleteById(id);
    }
}