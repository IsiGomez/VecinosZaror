package cl.zaror.recintos.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "recinto")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Recinto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Column(nullable = false, unique = true)
    private String nombre;

    private String descripcion = "";

    @NotNull @Min(value = 1, message = "La capacidad debe ser mayor a 0")
    private Integer capacidadPersonas;

    @NotNull @Min(value = 0, message = "La tarifa no puede ser negativa")
    private Long tarifaBase;

    private Boolean activo = true;
}