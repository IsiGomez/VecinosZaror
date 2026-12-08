package cl.zaror.finanzas.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "informe_financiero")
@Getter             @Setter
@AllArgsConstructor @NoArgsConstructor
public class InformeFinanciero {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String titulo;

    private Long periodoInicio;

    private Long periodoFin;

    private Long totalIngresos;

    private Long totalGastos;

    private Long saldo;

    private String observaciones;

    private Long generadoPorId;

    private Long fechaGeneracion;

    private Boolean publicado;

}
