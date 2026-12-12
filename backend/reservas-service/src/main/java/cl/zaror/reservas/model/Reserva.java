package cl.zaror.reservas.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "reserva")
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long usuarioId;

    private Long recintoId;

    /** Milisegundos (epoch) */
    private Long fechaHoraInicio;

    private Long fechaHoraFin;

    private String motivo;

    private Integer numeroAsistentes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private EstadoReserva estado;

    private Long montoTotal;

    private Long gestionadaPorId;

    private String observacion;

    private Long fechaSolicitud;

    /** Si dos gestores responden la misma reserva a la vez, el segundo falla con 409. */
    @Version
    private Long version;

}
