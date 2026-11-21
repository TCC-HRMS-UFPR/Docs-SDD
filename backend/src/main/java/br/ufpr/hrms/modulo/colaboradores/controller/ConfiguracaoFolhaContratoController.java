package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.AssociacaoCalculoContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ConfiguracaoFolhaContratoResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.DTO.EntradaContratualResponse;
import br.ufpr.hrms.modulo.colaboradores.DTO.ValorEntradaContratualRequest;
import br.ufpr.hrms.modulo.colaboradores.service.ConfiguracaoFolhaContratoService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

// Configuração da folha do contrato vigente do colaborador ({id} = colaborador, como no restante do módulo).
@RestController
@RequestMapping("/api/colaboradores/{id}/contrato/configuracao-folha")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class ConfiguracaoFolhaContratoController {

    private final ConfiguracaoFolhaContratoService service;

    public ConfiguracaoFolhaContratoController(ConfiguracaoFolhaContratoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ConfiguracaoFolhaContratoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(service.matriculaDoContratoVigente(id)));
    }

    @PostMapping("/entradas-contratuais")
    public ResponseEntity<EntradaContratualResponse> adicionarEntrada(
            @PathVariable Long id,
            @Valid @RequestBody EntradaContratualRequest request
    ) {
        EntradaContratualResponse criada = service.adicionarEntrada(service.matriculaDoContratoVigente(id), request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idEntrada}").buildAndExpand(criada.id()).toUri()).body(criada);
    }

    // O id devolvido muda se a linha antiga já foi usada em alguma folha.
    @PatchMapping("/entradas-contratuais/{idEntrada}")
    public ResponseEntity<EntradaContratualResponse> alterarValorEntrada(
            @PathVariable Long id,
            @PathVariable Long idEntrada,
            @Valid @RequestBody ValorEntradaContratualRequest request
    ) {
        return ResponseEntity.ok(service.alterarValorEntrada(service.matriculaDoContratoVigente(id), idEntrada, request));
    }

    // Exclusão lógica.
    @DeleteMapping("/entradas-contratuais/{idEntrada}")
    public ResponseEntity<Void> excluirEntrada(@PathVariable Long id, @PathVariable Long idEntrada) {
        service.excluirEntrada(service.matriculaDoContratoVigente(id), idEntrada);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/associacoes-calculo")
    public ResponseEntity<AssociacaoCalculoContratualResponse> adicionarAssociacao(
            @PathVariable Long id,
            @Valid @RequestBody AssociacaoCalculoContratualRequest request
    ) {
        AssociacaoCalculoContratualResponse criada =
                service.adicionarAssociacao(service.matriculaDoContratoVigente(id), request);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{idAssociacao}").buildAndExpand(criada.id()).toUri()).body(criada);
    }

    // Exclusão lógica.
    @DeleteMapping("/associacoes-calculo/{idAssociacao}")
    public ResponseEntity<Void> excluirAssociacao(@PathVariable Long id, @PathVariable Long idAssociacao) {
        service.excluirAssociacao(service.matriculaDoContratoVigente(id), idAssociacao);
        return ResponseEntity.noContent().build();
    }
}
