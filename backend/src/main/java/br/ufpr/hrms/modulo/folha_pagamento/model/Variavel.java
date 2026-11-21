package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
// JOINED: Calculo estende Variavel com a tabela calculo (só a expressão).
@Inheritance(strategy = InheritanceType.JOINED)
// Nome único por fluxo só entre as ativas: índice parcial criado por IndicesParciaisFolhaPagamento.
@Table(name = "variavel")
public class Variavel {

    // Nomes são referenciados como #NOME nas expressões SpEL (validado no service).
    public static final Pattern PADRAO_NOME = Pattern.compile("^[A-Z][A-Z0-9_]*$");

    // CONTRATUAL reservada: o valor vem de ContratoTrabalho.remuneracaoAtual, nunca de EntradaContratual.
    // Não pode ser excluída nem renomeada (o contrato já guarda o histórico e a regra de quem altera).
    public static final String NOME_REMUNERACAO = "REMUNERACAO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoVariavel tipo;

    // Nullable: preenchido se e somente se a variável é rubrica.
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TipoRubrica tipoRubrica;

    @Column(nullable = false)
    private Boolean flagObrigatoria = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fluxo_calculo", nullable = false)
    private FluxoCalculo fluxoCalculo;

    // Exclusão lógica: null = ativa. A linha fica para uploads e folhas antigos continuarem apontando para ela.
    private OffsetDateTime horaExclusao;

    public boolean estahAtiva() {
        return horaExclusao == null;
    }

    public void excluir(OffsetDateTime hora) {
        horaExclusao = hora;
    }

    public boolean ehRemuneracao() {
        return NOME_REMUNERACAO.equals(nome);
    }

    public boolean ehRubrica() {
        return tipoRubrica != null;
    }

    // Regra do diagrama: só ENTRADA alterna a obrigatoriedade.
    public void switchFlagObrigatoria() {
        if (tipo != TipoVariavel.ENTRADA) {
            throw new IllegalStateException("Somente variáveis do tipo ENTRADA podem alternar a obrigatoriedade.");
        }
        flagObrigatoria = !Boolean.TRUE.equals(flagObrigatoria);
    }
}
