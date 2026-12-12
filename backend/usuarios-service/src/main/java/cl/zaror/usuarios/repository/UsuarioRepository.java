package cl.zaror.usuarios.repository;

import cl.zaror.usuarios.model.Usuario;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<Usuario> findByRol_NombreIn(Collection<String> nombres, Sort sort);

    List<Usuario> findDistinctByRol_Permisos_Codigo(String codigo, Sort sort);

}
