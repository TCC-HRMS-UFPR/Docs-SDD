package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "upload")
public class Upload {

    private static final int TAMANHO_MENSAGEM = 2000;
    private static final String SEPARADOR_MATRICULAS = ",";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // REVISAR: descomentar quando o responsável vier do token.
    // Nome distinto de id_colaborador (dono das entradas em EntradaColaborador).
    //@ManyToOne(fetch = FetchType.LAZY, optional = false)
    //@JoinColumn(name = "id_colaborador_responsavel", nullable = false)
    //private Colaborador colaboradorResponsavel;

    // Identificador do usuário (sujeito do token) que enviou o upload, gravado no envio. Usado como ator
    // da auditoria do cálculo, inclusive quando ele é retomado após um reinício (sem requisição/token).
    @Column(nullable = false)
    private String identificadorResponsavel;

    // OffsetDateTime: a API trafega ISO 8601 com offset (UTC-3).
    @Column(nullable = false)
    private OffsetDateTime horario;

    // Competência e fluxo vêm pela classe associativa.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_status_competencia_fluxo_calculo", nullable = false)
    private StatusCompetenciaFluxoCalculo statusCompetenciaFluxoCalculo;

    // Nasce CALCULANDO (processamento assíncrono).
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusUpload status = StatusUpload.CALCULANDO;

    // Preenchida só quando status = FALHO.
    @Column(length = TAMANHO_MENSAGEM)
    private String mensagemFalha;

    // Matrículas de contratos ativos ausentes no upload, gravadas no envio (o status do contrato muda com o tempo).
    @Column(columnDefinition = "text")
    private String contratosAusentes;

    // Cascade: entradas do upload são salvas/removidas junto com ele.
    @OneToMany(mappedBy = "upload", cascade = CascadeType.ALL, orphanRemoval = true)
    private final List<EntradaColaborador> entradasColaborador = new ArrayList<>();

    public void concluirCalculo() {
        status = StatusUpload.CALCULADO;
        mensagemFalha = null;
    }

    public void falhar(String mensagem) {
        status = StatusUpload.FALHO;
        String texto = mensagem == null || mensagem.isBlank() ? "Falha não identificada." : mensagem;
        mensagemFalha = texto.length() > TAMANHO_MENSAGEM ? texto.substring(0, TAMANHO_MENSAGEM) : texto;
    }

    public List<String> getListaContratosAusentes() {
        if (contratosAusentes == null || contratosAusentes.isBlank()) {
            return List.of();
        }
        return Arrays.asList(contratosAusentes.split(SEPARADOR_MATRICULAS));
    }

    public void setListaContratosAusentes(List<String> matriculas) {
        contratosAusentes = matriculas.isEmpty() ? null : String.join(SEPARADOR_MATRICULAS, matriculas);
    }
}
