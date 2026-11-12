package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Totais só mudam por adicionarValorCalculado, por isso sem setters.
@Getter
@NoArgsConstructor
@Entity
@Table(name = "folha_pagamento")
public class FolhaPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Uma folha por contrato do upload; colaborador e contrato vêm daqui.
    @Setter
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_entrada_colaborador", nullable = false, unique = true)
    private EntradaColaborador entradaColaborador;

    // Uma única tabela; as quatro listas do diagrama são filtros desta.
    @Getter(AccessLevel.NONE)
    @OneToMany(mappedBy = "folhaPagamento", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<ValorCalculado> valoresCalculados = new ArrayList<>();

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalProventos = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalDescontos = BigDecimal.ZERO;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal salarioLiquido = BigDecimal.ZERO;

    public FolhaPagamento(EntradaColaborador entradaColaborador) {
        this.entradaColaborador = entradaColaborador;
    }

    public void adicionarValorCalculado(ValorCalculado valorCalculado) {
        TipoRubrica tipoRubrica = valorCalculado.getVariavel().getTipoRubrica();
        if (tipoRubrica != null) {
            // Arredonda antes de somar: o total bate com os centavos exibidos.
            valorCalculado.setValor(valorCalculado.getValor().setScale(2, RoundingMode.HALF_EVEN));
        }
        valorCalculado.setFolhaPagamento(this);
        valoresCalculados.add(valorCalculado);

        if (tipoRubrica == TipoRubrica.PROVENTO) {
            totalProventos = totalProventos.add(valorCalculado.getValor());
        } else if (tipoRubrica == TipoRubrica.DESCONTO) {
            totalDescontos = totalDescontos.add(valorCalculado.getValor());
        }
        salarioLiquido = totalProventos.subtract(totalDescontos);
    }

    public List<ValorCalculado> getValoresCalculados() {
        return Collections.unmodifiableList(valoresCalculados);
    }

    public List<ValorCalculado> getProventos() {
        return filtrar(valor -> valor.getVariavel().getTipoRubrica() == TipoRubrica.PROVENTO);
    }

    public List<ValorCalculado> getDescontos() {
        return filtrar(valor -> valor.getVariavel().getTipoRubrica() == TipoRubrica.DESCONTO);
    }

    public List<ValorCalculado> getInformativos() {
        return filtrar(valor -> valor.getVariavel().getTipoRubrica() == TipoRubrica.INFORMATIVO);
    }

    public List<ValorCalculado> getValoresNaoRubrica() {
        return filtrar(valor -> !valor.getVariavel().ehRubrica());
    }

    private List<ValorCalculado> filtrar(Predicate<ValorCalculado> filtro) {
        return valoresCalculados.stream().filter(filtro).toList();
    }
}
