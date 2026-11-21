package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.DTO.FolhaPagamentoResponse;
import br.ufpr.hrms.modulo.folha_pagamento.DTO.MinhaCompetenciaResponse;
import br.ufpr.hrms.modulo.folha_pagamento.service.ProcessamentoFolhaService;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Folhas do usuário logado (fluxo FOLHA_PAGAMENTO), só de competências PUBLICADAS.
// Usuário que não é colaborador recebe 403; ADMIN não tem acesso.
@RestController
@RequestMapping("/api/eu/minhas-folhas/competencias")
@PreAuthorize("hasAnyRole('FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH')")
public class MinhasFolhasController {

    private final ProcessamentoFolhaService processamentoFolhaService;

    public MinhasFolhasController(ProcessamentoFolhaService processamentoFolhaService) {
        this.processamentoFolhaService = processamentoFolhaService;
    }

    @GetMapping
    public ResponseEntity<List<MinhaCompetenciaResponse>> listarCompetencias() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(processamentoFolhaService.listarMinhasCompetencias());
    }

    @GetMapping("/{anoMes}")
    public ResponseEntity<List<FolhaPagamentoResponse>> buscar(@PathVariable String anoMes) {
        AnoMes competencia = AnoMes.de(anoMes);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(processamentoFolhaService.buscarMinhasFolhas(competencia.ano(), competencia.mes()));
    }
}
