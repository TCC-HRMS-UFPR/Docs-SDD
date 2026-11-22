package br.ufpr.hrms.modulo.admissao.controller;

import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoDetalheResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoEmAndamentoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoEfetivadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarContratoAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDadosPessoaisAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.ContratoAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AtualizarDependentesAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DependentesAdmissaoResponse;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import java.util.List;
import br.ufpr.hrms.modulo.admissao.service.AdmissaoService;
import br.ufpr.hrms.modulo.admissao.validation.CpfValido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/admissoes")
@PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
public class AdmissaoController {

    private final AdmissaoService admissaoService;

    public AdmissaoController(AdmissaoService admissaoService) {
        this.admissaoService = admissaoService;
    }

    @GetMapping("/disponibilidade-cpf")
    public ResponseEntity<DisponibilidadeCpfResponse> verificarDisponibilidadeCpf(
            @RequestParam @NotBlank @CpfValido String cpf
    ) {
        return ResponseEntity.ok(admissaoService.verificarDisponibilidadeCpf(cpf));
    }

    @PostMapping
    public ResponseEntity<AdmissaoCriadaResponse> iniciar(@Valid @RequestBody CriarAdmissaoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admissaoService.iniciar(request));
    }

    @GetMapping
    public ResponseEntity<List<AdmissaoEmAndamentoResponse>> listarEmAndamento() {
        return ResponseEntity.ok(admissaoService.listarEmAndamento());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdmissaoDetalheResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(admissaoService.buscar(id));
    }

    @PostMapping("/{id}/cancelamento")
    public ResponseEntity<AdmissaoCanceladaResponse> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(admissaoService.cancelar(id));
    }

    @PutMapping("/{id}/dados-pessoais")
    public ResponseEntity<AdmissaoDetalheResponse> atualizarDadosPessoais(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarDadosPessoaisAdmissaoRequest request
    ) {
        return ResponseEntity.ok(admissaoService.atualizarDadosPessoais(id, request));
    }

    @PutMapping("/{id}/dependentes")
    public ResponseEntity<DependentesAdmissaoResponse> atualizarDependentes(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarDependentesAdmissaoRequest request
    ) {
        return ResponseEntity.ok(admissaoService.atualizarDependentes(id, request));
    }

    @PutMapping("/{id}/contrato")
    public ResponseEntity<ContratoAdmissaoResponse> atualizarContrato(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarContratoAdmissaoRequest request
    ) {
        return ResponseEntity.ok(admissaoService.atualizarContrato(id, request));
    }

    @PostMapping("/{id}/efetivacao")
    public ResponseEntity<AdmissaoEfetivadaResponse> efetivar(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store, private")
                .body(admissaoService.efetivar(id));
    }
}
