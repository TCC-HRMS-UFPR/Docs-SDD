package br.ufpr.hrms.modulo.folha_pagamento.model;

import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "status_competencia_fluxo_calculo",
        // Substitui a PK composta do diagrama.
        uniqueConstraints = @UniqueConstraint(
                name = "uk_status_competencia_fluxo_calculo",
                columnNames = {"id_competencia", "nome_fluxo_calculo"}
        )
)
public class StatusCompetenciaFluxoCalculo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", nullable = false)
    private Competencia competencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nome_fluxo_calculo", nullable = false)
    private FluxoCalculo fluxoCalculo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusCompetencia status;

    // Nullable: FK circular com Upload (salva-se o status antes do 1º upload).
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_upload_utilizado")
    private Upload uploadUtilizado;

    // Sem cascade: Upload é persistido pelo próprio repository.
    @OneToMany(mappedBy = "statusCompetenciaFluxoCalculo")
    private final List<Upload> uploadsRealizados = new ArrayList<>();

    @Column(precision = 19, scale = 2)
    private BigDecimal totalBrutoCalculado;

    private Integer totalContratosCalculados;

    // Controle otimista: fechamento, reabertura, publicação, seleção e cálculo concorrentes não se
    // sobrescrevem; o segundo recebe 409. Padrão 0 no DDL porque o seed "demo" insere sem esta coluna.
    @Version
    @ColumnDefault("0")
    @Column(nullable = false)
    private long versao;

    public StatusCompetenciaFluxoCalculo(Competencia competencia, FluxoCalculo fluxoCalculo) {
        this.competencia = competencia;
        this.fluxoCalculo = fluxoCalculo;
        this.status = StatusCompetencia.ABERTA;
    }

    // Transições de status ficam aqui; os services só orquestram.

    public boolean aceitaUploads() {
        return status == StatusCompetencia.ABERTA || status == StatusCompetencia.CALCULADA;
    }

    // Novo upload vira o selecionado na hora; o status só muda quando o cálculo termina.
    public void selecionarNovoUpload(Upload upload) {
        exigirAceitaUploads();
        uploadUtilizado = upload;
    }

    public void registrarCalculoConcluido(Upload upload, BigDecimal totalBruto, int totalContratos) {
        if (ehSelecionado(upload)) {
            status = StatusCompetencia.CALCULADA;
            totalBrutoCalculado = totalBruto;
            totalContratosCalculados = totalContratos;
        }
    }

    // Upload FALHO: volta a ABERTA e nenhum upload fica selecionado.
    public void registrarFalha(Upload upload) {
        if (ehSelecionado(upload)) {
            uploadUtilizado = null;
            status = StatusCompetencia.ABERTA;
            totalBrutoCalculado = null;
            totalContratosCalculados = null;
        }
    }

    // Escolha manual: só upload CALCULADO desta competência/fluxo, com a competência aberta ou calculada.
    public void selecionarUploadCalculado(Upload upload, BigDecimal totalBruto, int totalContratos) {
        exigirAceitaUploads();
        if (uploadUtilizado != null && uploadUtilizado.getStatus() == StatusUpload.CALCULANDO) {
            throw new ConflitoFolhaPagamentoException("Há um upload em cálculo nesta competência.");
        }
        if (upload.getStatus() != StatusUpload.CALCULADO || upload.getStatusCompetenciaFluxoCalculo() != this) {
            throw new ConflitoFolhaPagamentoException("Só um upload CALCULADO desta competência pode ser selecionado.");
        }
        uploadUtilizado = upload;
        registrarCalculoConcluido(upload, totalBruto, totalContratos);
    }

    public void fechar() {
        exigirStatus(StatusCompetencia.CALCULADA, "fechar");
        if (uploadUtilizado != null && uploadUtilizado.getStatus() == StatusUpload.CALCULANDO) {
            throw new ConflitoFolhaPagamentoException("Não é possível fechar com um upload em cálculo.");
        }
        status = StatusCompetencia.FECHADA;
    }

    public void reabrir() {
        exigirStatus(StatusCompetencia.FECHADA, "reabrir");
        status = StatusCompetencia.CALCULADA;
    }

    public void publicar() {
        exigirStatus(StatusCompetencia.FECHADA, "publicar");
        status = StatusCompetencia.PUBLICADA;
    }

    public void despublicar() {
        exigirStatus(StatusCompetencia.PUBLICADA, "despublicar");
        status = StatusCompetencia.FECHADA;
    }

    private boolean ehSelecionado(Upload upload) {
        return uploadUtilizado != null && uploadUtilizado.getId() != null
                && uploadUtilizado.getId().equals(upload.getId());
    }

    private void exigirAceitaUploads() {
        if (!aceitaUploads()) {
            throw new ConflitoFolhaPagamentoException("A competência está " + status + " e não aceita uploads.");
        }
    }

    private void exigirStatus(StatusCompetencia esperado, String operacao) {
        if (status != esperado) {
            throw new ConflitoFolhaPagamentoException(
                    "Não é possível " + operacao + " uma competência " + status + " (exige " + esperado + ").");
        }
    }
}
