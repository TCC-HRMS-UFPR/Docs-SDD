package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "valor_calculado",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_valor_calculado_folha_pagamento_variavel",
                columnNames = {"id_folha_pagamento", "id_variavel"}
        )
)
public class ValorCalculado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Preenchido por FolhaPagamento.adicionarValorCalculado.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_folha_pagamento", nullable = false)
    private FolhaPagamento folhaPagamento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_variavel", nullable = false)
    private Variavel variavel;

    // Escala 10, a do cálculo; rubricas chegam arredondadas a 2 casas.
    @Column(nullable = false, precision = 29, scale = 10)
    private BigDecimal valor;

    // Só para variáveis CONTRATUAL: a linha de onde o valor veio. Mostra qual valor cada folha usou e marca a
    // linha como "já usada em cálculo" (editá-la passa a gerar uma nova linha, ver ConfiguracaoFolhaContratoService).
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_entrada_contratual")
    private EntradaContratual entradaContratual;

    public ValorCalculado(Variavel variavel, BigDecimal valor) {
        this.variavel = variavel;
        this.valor = valor;
    }

    public ValorCalculado(Variavel variavel, BigDecimal valor, EntradaContratual entradaContratual) {
        this(variavel, valor);
        this.entradaContratual = entradaContratual;
    }
}
