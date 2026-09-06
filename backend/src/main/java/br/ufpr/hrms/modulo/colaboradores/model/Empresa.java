package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "empresas")
public class Empresa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String razaoSocial;

    @Column(name = "cnpj_principal", nullable = false, unique = true, length = 14)
    private String cnpjPrincipal;

    @Column(nullable = false, length = 80)
    private String enquadramentoTributario;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal aliquotaRat;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal fatorFap;

    @OneToMany(mappedBy = "empresa")
    private final List<Estabelecimento> estabelecimentos = new ArrayList<>();
}
