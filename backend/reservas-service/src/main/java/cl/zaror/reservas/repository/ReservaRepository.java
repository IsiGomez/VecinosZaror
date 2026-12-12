package cl.zaror.reservas.repository;

import cl.zaror.reservas.model.EstadoReserva;
import cl.zaror.reservas.model.Reserva;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    List<Reserva> findByUsuarioId(Long usuarioId, Sort sort);

    @Query("""
            select count(r) from Reserva r
            where r.recintoId = :recintoId
              and r.estado in :estados
              and r.fechaHoraInicio < :fin
              and r.fechaHoraFin > :inicio
            """)
    long contarSolapadas(@Param("recintoId") Long recintoId,
                         @Param("estados") Collection<EstadoReserva> estados,
                         @Param("inicio") Long inicio,
                         @Param("fin") Long fin);

    @Query("""
            select r from Reserva r
            where r.recintoId = :recintoId
              and r.estado in :estados
              and r.fechaHoraInicio < :hasta
              and r.fechaHoraFin > :desde
            order by r.fechaHoraInicio
            """)
    List<Reserva> buscarOcupacion(@Param("recintoId") Long recintoId,
                                  @Param("estados") Collection<EstadoReserva> estados,
                                  @Param("desde") Long desde,
                                  @Param("hasta") Long hasta);

}
