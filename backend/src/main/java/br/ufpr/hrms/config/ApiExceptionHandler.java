package br.ufpr.hrms.config;

import br.ufpr.hrms.exception.CnpjJaCadastradoException;
import br.ufpr.hrms.exception.FaixaSalarialInvalidaException;
import br.ufpr.hrms.exception.HierarquiaDepartamentoInvalidaException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEditavelException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoEfetivavelException;
import br.ufpr.hrms.modulo.admissao.exception.ContratoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.exception.DependentesDuplicadosException;
import br.ufpr.hrms.modulo.admissao.exception.ContaAcessoJaExisteException;
import br.ufpr.hrms.modulo.admissao.exception.EmailPessoalJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.exception.ProvisionamentoIdentidadeException;
import br.ufpr.hrms.modulo.admissao.notificacao.EntregaPrimeiroAcessoException;
import br.ufpr.hrms.modulo.colaboradores.exception.CargoComContratoAtivoException;
import br.ufpr.hrms.modulo.colaboradores.exception.AlteracaoContratualInvalidaException;
import br.ufpr.hrms.modulo.colaboradores.exception.DependenteInvalidoException;
import br.ufpr.hrms.modulo.documentos.exception.ArmazenamentoDocumentosIndisponivelException;
import br.ufpr.hrms.modulo.documentos.exception.DocumentoAdmissaoInvalidoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.JustificativaInvalidaException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.motor.MotorCalculoException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import jakarta.validation.ConstraintViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ProblemDetail> handleResponseStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(exception.getBody());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleInvalidBody(MethodArgumentNotValidException exception) {
        List<String> messages = exception.getBindingResult().getAllErrors().stream()
                .map(error -> error.getDefaultMessage() == null ? "Campo inválido." : error.getDefaultMessage())
                .distinct().sorted().toList();
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos", String.join(". ", messages));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody() {
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Não foi possível ler os dados. Verifique os formatos, números e datas informados.");
    }

    @ExceptionHandler({HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleInvalidParameter() {
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos", "Um ou mais parâmetros são inválidos.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> handleUploadTooLarge() {
        return problem(HttpStatus.CONTENT_TOO_LARGE, "Arquivo muito grande", "O arquivo deve ter no máximo 10 MiB.");
    }

    @ExceptionHandler(CpfJaCadastradoException.class)
    public ResponseEntity<ProblemDetail> handleCpfJaCadastrado(CpfJaCadastradoException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("CPF já cadastrado");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(EmailPessoalJaCadastradoException.class)
    public ResponseEntity<ProblemDetail> handleEmailPessoalJaCadastrado(EmailPessoalJaCadastradoException exception) {
        return problem(HttpStatus.CONFLICT, "E-mail pessoal já cadastrado", exception.getMessage());
    }

    @ExceptionHandler(ContaAcessoJaExisteException.class)
    public ResponseEntity<ProblemDetail> handleContaAcessoJaExiste(ContaAcessoJaExisteException exception) {
        return problem(HttpStatus.CONFLICT, "Conta de acesso já existe", exception.getMessage());
    }

    @ExceptionHandler(CnpjJaCadastradoException.class)
    public ResponseEntity<ProblemDetail> handleCnpjJaCadastrado(CnpjJaCadastradoException exception) {
        return problem(HttpStatus.CONFLICT, "CNPJ já cadastrado", exception.getMessage());
    }

    @ExceptionHandler(FaixaSalarialInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleFaixaSalarialInvalida(FaixaSalarialInvalidaException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Faixa salarial inválida", exception.getMessage());
    }

    @ExceptionHandler(HierarquiaDepartamentoInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleHierarquiaDepartamentoInvalida(
            HierarquiaDepartamentoInvalidaException exception
    ) {
        return problem(HttpStatus.BAD_REQUEST, "Hierarquia de departamentos inválida", exception.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ProblemDetail> handleRecursoNaoEncontrado(RecursoNaoEncontradoException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso não encontrado", exception.getMessage());
    }

    @ExceptionHandler(AdmissaoNaoCancelavelException.class)
    public ResponseEntity<ProblemDetail> handleAdmissaoNaoCancelavel(AdmissaoNaoCancelavelException exception) {
        return problem(HttpStatus.CONFLICT, "Admissão não pode ser cancelada", exception.getMessage());
    }

    @ExceptionHandler(AdmissaoNaoEditavelException.class)
    public ResponseEntity<ProblemDetail> handleAdmissaoNaoEditavel(AdmissaoNaoEditavelException exception) {
        return problem(HttpStatus.CONFLICT, "Admissão não pode ser alterada", exception.getMessage());
    }

    @ExceptionHandler(AdmissaoNaoEfetivavelException.class)
    public ResponseEntity<ProblemDetail> handleAdmissaoNaoEfetivavel(AdmissaoNaoEfetivavelException exception) {
        return problem(HttpStatus.CONFLICT, "Admissão não pode ser efetivada", exception.getMessage());
    }

    @ExceptionHandler(ContratoAdmissaoInvalidoException.class)
    public ResponseEntity<ProblemDetail> handleContratoAdmissaoInvalido(ContratoAdmissaoInvalidoException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Contrato de admissão inválido", exception.getMessage());
    }

    @ExceptionHandler(ProvisionamentoIdentidadeException.class)
    public ResponseEntity<ProblemDetail> handleProvisionamentoIdentidade(ProvisionamentoIdentidadeException exception) {
        return problem(HttpStatus.BAD_GATEWAY, "Provisionamento de identidade indisponível", exception.getMessage());
    }

    @ExceptionHandler(CargoComContratoAtivoException.class)
    public ResponseEntity<ProblemDetail> handleCargoComContratoAtivo(CargoComContratoAtivoException exception) {
        return problem(HttpStatus.CONFLICT, "Cargo possui contratos ativos", exception.getMessage());
    }

    @ExceptionHandler(AlteracaoContratualInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleAlteracaoContratualInvalida(AlteracaoContratualInvalidaException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Alteração contratual inválida", exception.getMessage());
    }

    @ExceptionHandler(DependentesDuplicadosException.class)
    public ResponseEntity<ProblemDetail> handleDependentesDuplicados(DependentesDuplicadosException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Dependentes duplicados", exception.getMessage());
    }

    @ExceptionHandler(DependenteInvalidoException.class)
    public ResponseEntity<ProblemDetail> handleDependenteInvalido(DependenteInvalidoException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Dependente inválido", exception.getMessage());
    }

    @ExceptionHandler(DocumentoAdmissaoInvalidoException.class)
    public ResponseEntity<ProblemDetail> handleDocumentoAdmissaoInvalido(DocumentoAdmissaoInvalidoException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Documento de admissão inválido", exception.getMessage());
    }

    @ExceptionHandler(ArmazenamentoDocumentosIndisponivelException.class)
    public ResponseEntity<ProblemDetail> handleArmazenamentoDocumentosIndisponivel(
            ArmazenamentoDocumentosIndisponivelException exception
    ) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Armazenamento de documentos indisponível", exception.getMessage());
    }

    @ExceptionHandler(EntregaPrimeiroAcessoException.class)
    public ResponseEntity<ProblemDetail> handleEntregaPrimeiroAcesso(EntregaPrimeiroAcessoException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Instruções de acesso indisponíveis", exception.getMessage());
    }

    @ExceptionHandler(ConflitoFolhaPagamentoException.class)
    public ResponseEntity<ProblemDetail> handleConflitoFolhaPagamento(ConflitoFolhaPagamentoException exception) {
        return problem(HttpStatus.CONFLICT, "Operação não permitida na folha de pagamento", exception.getMessage());
    }

    // Duas operações alteraram a mesma competência ao mesmo tempo (@Version); a segunda é recusada.
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ProblemDetail> handleConcorrencia(OptimisticLockingFailureException exception) {
        return problem(HttpStatus.CONFLICT, "Alteração concorrente",
                "O registro foi alterado por outra operação. Recarregue a página e tente de novo.");
    }

    @ExceptionHandler(JustificativaInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleJustificativaInvalida(JustificativaInvalidaException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Justificativa inválida", exception.getMessage());
    }

    @ExceptionHandler(RegraFolhaPagamentoException.class)
    public ResponseEntity<ProblemDetail> handleRegraFolhaPagamento(RegraFolhaPagamentoException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Dados da folha de pagamento inválidos", exception.getMessage());
    }

    @ExceptionHandler(MotorCalculoException.class)
    public ResponseEntity<ProblemDetail> handleMotorCalculo(MotorCalculoException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Configuração de cálculo inválida", exception.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Dados inválidos", "Um ou mais parâmetros são inválidos.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Void> handleAccessDenied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    @ExceptionHandler(br.ufpr.hrms.modulo.identidade.IdentidadeIndisponivelException.class)
    public ResponseEntity<ProblemDetail> handleIdentidadeIndisponivel(br.ufpr.hrms.modulo.identidade.IdentidadeIndisponivelException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Identidade indisponível", exception.getMessage());
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return ResponseEntity.status(status).body(problem);
    }
}
