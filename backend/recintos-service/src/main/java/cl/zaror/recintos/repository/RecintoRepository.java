package cl.zaror.recintos.repository;

import cl.zaror.recintos.model.Recinto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RecintoRepository extends JpaRepository<Recinto, Long> {
    Optional<Recinto> findByNombreIgnoreCase(String nombre);
}