package cl.zaror.finanzas.repository;

import cl.zaror.finanzas.model.Pago;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    List<Pago> findByReservaId(Long reservaId, Sort sort);

    List<Pago> findByReservaIdIn(Collection<Long> reservaIds);

    List<Pago> findByReservaIdAndDevueltoFalse(Long reservaId);

    @Query("select coalesce(sum(p.monto), 0) from Pago p where p.reservaId = :reservaId and p.devuelto = false")
    long sumarVigentes(@Param("reservaId") Long reservaId);

    @Query("select coalesce(sum(p.monto), 0) from Pago p where p.devuelto = false")
    long sumarIngresos();

    @Query("""
            select coalesce(sum(p.monto), 0) from Pago p
            where p.devuelto = false and p.fechaPago between :desde and :hasta
            """)
    long sumarIngresos(@Param("desde") Long desde, @Param("hasta") Long hasta);

}
