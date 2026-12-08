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
@Table(name = "gasto")
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class Gasto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private CategoriaGasto categoria;

    private String descripcion;

    private Long monto;

    /** Milisegundos (epoch). */
    private Long fechaGasto;

    /** Nombre del archivo de la boleta guardado en el servidor (null si no tiene). */
    private String comprobanteArchivo;

    private String comprobanteTipo;

    private Long registradoPorId;

}
