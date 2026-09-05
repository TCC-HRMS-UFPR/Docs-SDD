package br.ufpr.hrms.config;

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
}
