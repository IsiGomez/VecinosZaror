package cl.zaror.usuarios.repository;

import cl.zaror.usuarios.model.Permiso;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {
}
