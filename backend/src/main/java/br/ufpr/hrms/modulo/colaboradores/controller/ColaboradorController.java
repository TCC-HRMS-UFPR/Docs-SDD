package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarContratoColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AtualizarDadosPessoaisColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.ColaboradorAtivoDetalheResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ColaboradorAtivoResumoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.DependenteColaboradorRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.DependenteColaboradorResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.HistoricoCadastralColaboradorResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.HistoricoContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.service.GestaoColaboradorService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Rotas de RH para manutenção de colaboradores já efetivados. */
@RestController
@RequestMapping("/api/colaboradores")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class ColaboradorController {

    private final GestaoColaboradorService gestaoColaboradorService;

    public ColaboradorController(GestaoColaboradorService gestaoColaboradorService) {
        this.gestaoColaboradorService = gestaoColaboradorService;
    }

    @GetMapping
    public ResponseEntity<List<ColaboradorAtivoResumoResponse>> listar(@RequestParam(defaultValue = "") String busca) {
        return ResponseEntity.ok(gestaoColaboradorService.listarAtivos(busca));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ColaboradorAtivoDetalheResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(gestaoColaboradorService.buscarAtivo(id));
    }

    @PutMapping("/{id}/dados-pessoais")
    public ResponseEntity<ColaboradorAtivoDetalheResponse> atualizarDadosPessoais(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarDadosPessoaisColaboradorRequest request
    ) {
        return ResponseEntity.ok(gestaoColaboradorService.atualizarDadosPessoais(id, request));
    }

    @PutMapping("/{id}/contrato")
    public ResponseEntity<ColaboradorAtivoDetalheResponse> atualizarContrato(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarContratoColaboradorRequest request
    ) {
        return ResponseEntity.ok(gestaoColaboradorService.atualizarContrato(id, request));
    }

    @GetMapping("/{id}/dependentes")
    public ResponseEntity<List<DependenteColaboradorResponse>> listarDependentes(@PathVariable Long id) {
        return ResponseEntity.ok(gestaoColaboradorService.listarDependentes(id));
    }

    @PostMapping("/{id}/dependentes")
    public ResponseEntity<DependenteColaboradorResponse> criarDependente(
            @PathVariable Long id,
            @Valid @RequestBody DependenteColaboradorRequest request
    ) {
        return ResponseEntity.status(201).body(gestaoColaboradorService.criarDependente(id, request));
    }

    @PutMapping("/{id}/dependentes/{dependenteId}")
    public ResponseEntity<DependenteColaboradorResponse> atualizarDependente(
            @PathVariable Long id,
            @PathVariable Long dependenteId,
            @Valid @RequestBody DependenteColaboradorRequest request
    ) {
        return ResponseEntity.ok(gestaoColaboradorService.atualizarDependente(id, dependenteId, request));
    }

    @DeleteMapping("/{id}/dependentes/{dependenteId}")
    public ResponseEntity<Void> inativarDependente(@PathVariable Long id, @PathVariable Long dependenteId) {
        gestaoColaboradorService.inativarDependente(id, dependenteId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/historico/cadastral")
    public ResponseEntity<List<HistoricoCadastralColaboradorResponse>> historicoCadastral(@PathVariable Long id) {
        return ResponseEntity.ok(gestaoColaboradorService.historicoCadastral(id));
    }

    @GetMapping("/{id}/historico/contratual")
    public ResponseEntity<List<HistoricoContratualResponse>> historicoContratual(@PathVariable Long id) {
        return ResponseEntity.ok(gestaoColaboradorService.historicoContratual(id));
    }
}
