package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.AlterarStatusCompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaRequest;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.CompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.SelecionarUploadRequest;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoCompetencia;
import br.ufpr.hrms.modulo.folha_pagamento.service.CompetenciaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// {anoMes} = AAAA-MM; o tipo é sempre ORDINARIA por ora (13º fora do escopo).
@RestController
@RequestMapping("/api/fluxos-calculo/{fluxo}/competencias")
public class CompetenciaController {

    private static final TipoCompetencia TIPO = TipoCompetencia.ORDINARIA;

    private final CompetenciaService competenciaService;

    public CompetenciaController(CompetenciaService competenciaService) {
        this.competenciaService = competenciaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<List<CompetenciaResponse>> listar(@PathVariable String fluxo) {
        return ResponseEntity.ok(competenciaService.listar(fluxo));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<CompetenciaResponse> criar(
            @PathVariable String fluxo,
            @Valid @RequestBody CompetenciaRequest request
    ) {
        CompetenciaResponse criada = competenciaService.criar(fluxo, request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{anoMes}")
                .buildAndExpand(AnoMes.texto(criada.ano(), criada.mes())).toUri()).body(criada);
    }

    @GetMapping("/{anoMes}")
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<CompetenciaResponse> buscar(@PathVariable String fluxo, @PathVariable String anoMes) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(competenciaService.buscar(fluxo, competencia.ano(), competencia.mes(), TIPO));
    }

    // Só sem uploads em nenhum fluxo.
    @DeleteMapping("/{anoMes}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<Void> excluir(@PathVariable String fluxo, @PathVariable String anoMes) {
        AnoMes competencia = AnoMes.de(anoMes);
        competenciaService.excluir(fluxo, competencia.ano(), competencia.mes(), TIPO);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{anoMes}")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<CompetenciaResponse> alterarStatus(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @Valid @RequestBody AlterarStatusCompetenciaRequest request
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(competenciaService.alterarStatus(
                fluxo, competencia.ano(), competencia.mes(), TIPO, request.status(), request.justificativa()));
    }

    @PutMapping("/{anoMes}/upload-utilizado")
    @PreAuthorize("hasRole('GESTOR_RH')")
    public ResponseEntity<CompetenciaResponse> selecionarUpload(
            @PathVariable String fluxo,
            @PathVariable String anoMes,
            @Valid @RequestBody SelecionarUploadRequest request
    ) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok(competenciaService.selecionarUpload(
                fluxo, competencia.ano(), competencia.mes(), TIPO, request.idUpload()));
    }
}
