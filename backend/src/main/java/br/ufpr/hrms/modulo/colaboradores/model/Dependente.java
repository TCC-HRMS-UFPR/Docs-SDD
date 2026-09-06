package br.ufpr.hrms.modulo.colaboradores.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "dependentes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_dependentes_colaborador_cpf",
                columnNames = {"colaborador_id", "cpf"}
        )
)
public class Dependente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_completo", nullable = false, length = 150)
    private String nomeCompleto;

    @Column(nullable = false, length = 11)
    private String cpf;

    @Column(name = "data_nascimento", nullable = false)
    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private GrauParentesco grauParentesco;

    @Column(nullable = false)
    private Boolean incideIrrf = false;

    @Column(nullable = false)
    private Boolean elegivelSalarioFamilia = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusDependente status = StatusDependente.ATIVO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Colaborador colaborador;
}
