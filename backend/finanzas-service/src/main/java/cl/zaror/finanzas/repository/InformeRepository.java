package cl.zaror.finanzas.repository;

import cl.zaror.finanzas.model.InformeFinanciero;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InformeRepository extends JpaRepository<InformeFinanciero, Long> {

    List<InformeFinanciero> findByPublicadoTrue(Sort sort);

}
