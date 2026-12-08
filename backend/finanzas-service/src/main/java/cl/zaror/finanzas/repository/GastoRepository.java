package cl.zaror.finanzas.repository;

import cl.zaror.finanzas.model.Gasto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GastoRepository extends JpaRepository<Gasto, Long> {

    @Query("select coalesce(sum(g.monto), 0) from Gasto g")
    long sumarGastos();

    @Query("select coalesce(sum(g.monto), 0) from Gasto g where g.fechaGasto between :desde and :hasta")
    long sumarGastos(@Param("desde") Long desde, @Param("hasta") Long hasta);

}
