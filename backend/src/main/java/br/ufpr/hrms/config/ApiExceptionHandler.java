package br.ufpr.hrms.config;

import br.ufpr.hrms.exception.FaixaSalarialInvalidaException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(CpfJaCadastradoException.class)
    public ResponseEntity<ProblemDetail> handleCpfJaCadastrado(CpfJaCadastradoException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("CPF já cadastrado");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problem);
    }

    @ExceptionHandler(FaixaSalarialInvalidaException.class)
    public ResponseEntity<ProblemDetail> handleFaixaSalarialInvalida(FaixaSalarialInvalidaException exception) {
        return problem(HttpStatus.BAD_REQUEST, "Faixa salarial inválida", exception.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ProblemDetail> handleRecursoNaoEncontrado(RecursoNaoEncontradoException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso não encontrado", exception.getMessage());
    }

    @ExceptionHandler(AdmissaoNaoCancelavelException.class)
    public ResponseEntity<ProblemDetail> handleAdmissaoNaoCancelavel(AdmissaoNaoCancelavelException exception) {
        return problem(HttpStatus.CONFLICT, "Admissão não pode ser cancelada", exception.getMessage());
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return ResponseEntity.status(status).body(problem);
    }
}
