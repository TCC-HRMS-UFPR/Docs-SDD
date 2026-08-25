package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.*;
import java.math.BigDecimal; 
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "cargos")
public class Cargo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 6)
    private String cbo;

    @Column(nullable = false)
    private BigDecimal pisoSalarial;

    @Column(nullable = false)
    private BigDecimal tetoSalarial;

    private Boolean ativo = true;
    
}