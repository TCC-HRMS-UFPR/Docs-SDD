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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import br.ufpr.hrms.modulo.folha_pagamento.model.AssociacaoCalculoContratual;
import br.ufpr.hrms.modulo.folha_pagamento.model.EntradaContratual;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "contratos_trabalho",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_contratos_trabalho_matricula",
                columnNames = "matricula"
        )
)
public class ContratoTrabalho {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 40)
    private String matricula;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TipoContrato tipoContrato;

    @Column(nullable = false)
    private LocalDate dataAdmissao;

    private LocalDate dataTerminoPrevista;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal remuneracaoAtual;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusContrato status;

    @Column(nullable = false)
    private Boolean clausulaAssecuratoria = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Colaborador colaborador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Cargo cargo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Departamento departamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private JornadaTrabalho jornadaTrabalho;

    @OneToMany(mappedBy = "contrato")
    private final List<AlteracaoContratual> alteracoes = new ArrayList<>();

    // Configuração da folha do contrato (ciclo de vida em ConfiguracaoFolhaContratoService). Inclui linhas
    // excluídas logicamente; o cálculo usa só as ativas.
    @OneToMany(mappedBy = "contrato")
    private final List<EntradaContratual> entradasContratuais = new ArrayList<>();

    @OneToMany(mappedBy = "contrato")
    private final List<AssociacaoCalculoContratual> associacoesCalculoContratual = new ArrayList<>();

    public void salvarComoRascunho(
            TipoContrato tipoContrato,
            LocalDate dataAdmissao,
            LocalDate dataTerminoPrevista,
            BigDecimal remuneracaoAtual,
            Boolean clausulaAssecuratoria,
            Colaborador colaborador,
            Cargo cargo,
            Departamento departamento,
            JornadaTrabalho jornadaTrabalho
    ) {
        this.tipoContrato = tipoContrato;
        this.dataAdmissao = dataAdmissao;
        this.dataTerminoPrevista = dataTerminoPrevista;
        this.remuneracaoAtual = remuneracaoAtual;
        this.clausulaAssecuratoria = clausulaAssecuratoria;
        this.colaborador = colaborador;
        this.cargo = cargo;
        this.departamento = departamento;
        this.jornadaTrabalho = jornadaTrabalho;
        this.status = StatusContrato.EM_ADMISSAO;
    }

    public void efetivar(String matricula) {
        this.matricula = matricula;
        this.status = StatusContrato.ATIVO;
    }

    public void atualizarContratoAtivo(
            TipoContrato tipoContrato,
            LocalDate dataTerminoPrevista,
            BigDecimal remuneracaoAtual,
            Boolean clausulaAssecuratoria,
            Cargo cargo,
            Departamento departamento,
            JornadaTrabalho jornadaTrabalho
    ) {
        if (this.status != StatusContrato.ATIVO) {
            throw new IllegalStateException("Somente contratos ativos podem ser atualizados.");
        }
        this.tipoContrato = tipoContrato;
        this.dataTerminoPrevista = dataTerminoPrevista;
        this.remuneracaoAtual = remuneracaoAtual;
        this.clausulaAssecuratoria = clausulaAssecuratoria;
        this.cargo = cargo;
        this.departamento = departamento;
        this.jornadaTrabalho = jornadaTrabalho;
    }

    public List<EntradaContratual> getEntradasContratuaisAtivas() {
        return entradasContratuais.stream().filter(entrada -> entrada.getHoraExclusao() == null).toList();
    }

    public List<AssociacaoCalculoContratual> getAssociacoesCalculoContratualAtivas() {
        return associacoesCalculoContratual.stream()
                .filter(associacao -> associacao.getHoraExclusao() == null)
                .toList();
    }

    public void cancelarRascunho() {
        if (this.status == StatusContrato.EM_ADMISSAO) {
            this.status = StatusContrato.CANCELADO;
        }
    }
}
