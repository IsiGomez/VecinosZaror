package cl.zaror.recintos.repository;

import cl.zaror.recintos.model.Recinto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecintoRepository extends JpaRepository<Recinto, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

}