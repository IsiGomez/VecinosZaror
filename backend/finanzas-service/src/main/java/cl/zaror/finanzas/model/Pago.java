package cl.zaror.finanzas.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "pago")
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long reservaId;

    private Long monto;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private MetodoPago metodo;

    /** Milisegundos (epoch). */
    private Long fechaPago;

    /** Nombre del archivo del comprobante guardado en el servidor (null si no tiene). */
    private String comprobanteArchivo;

    private String comprobanteTipo;

    private String observacion;

    private Long registradoPorId;

    private Boolean devuelto;

    private Long fechaDevolucion;

}
