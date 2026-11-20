package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.EntradaColaboradorRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadDetalheResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.UploadResponse;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.service.ProcessamentoFolhaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// Uploads de entradas e folhas calculadas de uma competência; sem PUT: corrigir exige novo upload.
@RestController
@RequestMapping("/api/fluxos-calculo/{fluxo}/competencias/{anoMes}/uploads")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class UploadController {

    private static final TipoCompetencia TIPO = TipoCompetencia.ORDINARIA;

    private final ProcessamentoFolhaService processamentoFolhaService;

    public UploadController(ProcessamentoFolhaService processamentoFolhaService) {
        this.processamentoFolhaService = processamentoFolhaService;
    }

    // 201 também quando o conteúdo é inválido: o upload fica gravado como FALHO, com o motivo.
    @PostMapping
    public ResponseEntity<UploadResponse> registrar(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @RequestBody @NotEmpty(message = "O upload deve ter ao menos uma matrícula")
            List<@Valid EntradaColaboradorRequest> itens
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        UploadResponse upload = processamentoFolhaService.registrarUpload(
                fluxo, competencia.ano(), competencia.mes(), TIPO, itens);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(upload.id()).toUri()).body(upload);
    }

    @GetMapping
    public ResponseEntity<List<UploadResponse>> listar(@PathVariable String fluxo, @PathVariable String anoMes) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(processamentoFolhaService.listarUploads(
                fluxo, competencia.ano(), competencia.mes(), TIPO));
    }

    // Também serve para acompanhar o status do cálculo.
    @GetMapping("/{id}")
    public ResponseEntity<UploadDetalheResponse> buscar(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @PathVariable Long id
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(processamentoFolhaService.buscarUpload(
                fluxo, competencia.ano(), competencia.mes(), TIPO, id));
    }

    @GetMapping("/{id}/folhas")
    public ResponseEntity<List<FolhaPagamentoResponse>> listarFolhas(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @PathVariable Long id
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(processamentoFolhaService.listarFolhas(
                fluxo, competencia.ano(), competencia.mes(), TIPO, id));
    }

    @GetMapping("/{id}/folhas/{matricula}")
    public ResponseEntity<FolhaPagamentoResponse> buscarFolha(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @PathVariable Long id,
            @PathVariable String matricula
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(processamentoFolhaService.buscarFolha(
                fluxo, competencia.ano(), competencia.mes(), TIPO, id, matricula));
    }
}
