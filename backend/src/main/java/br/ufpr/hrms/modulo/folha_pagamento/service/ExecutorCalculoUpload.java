package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.modulo.folha_pagamento.exception.ConflitoFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.exception.RegraFolhaPagamentoException;
import br.ufpr.hrms.modulo.folha_pagamento.model.StatusUpload;
import br.ufpr.hrms.modulo.folha_pagamento.motor.MotorCalculoException;
import br.ufpr.hrms.modulo.folha_pagamento.repository.UploadRepository;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Roda os cálculos fora da requisição. Pool próprio (não é bean Executor) para não substituir
// o executor padrão do Spring Boot usado por outros módulos.
@Component
public class ExecutorCalculoUpload {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExecutorCalculoUpload.class);
    private static final int THREADS = 2;

    private final ProcessamentoFolhaService processamentoFolhaService;
    private final UploadRepository uploadRepository;
    private final ExecutorService executor;

    public ExecutorCalculoUpload(ProcessamentoFolhaService processamentoFolhaService, UploadRepository uploadRepository) {
        this.processamentoFolhaService = processamentoFolhaService;
        this.uploadRepository = uploadRepository;
        AtomicInteger contador = new AtomicInteger();
        // Daemon: um desligamento interrompe o cálculo; o upload segue CALCULANDO e é retomado no próximo início.
        this.executor = Executors.newFixedThreadPool(THREADS, tarefa -> {
            Thread thread = new Thread(tarefa, "calculo-folha-" + contador.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }

    // Só depois do commit: a thread do cálculo precisa enxergar o upload gravado.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoRegistrarUpload(UploadRegistradoEvent evento) {
        agendar(evento.idUpload(), evento.identificadorResponsavel());
    }

    // Retomada automática dos uploads interrompidos por um reinício.
    @EventListener(ApplicationReadyEvent.class)
    public void retomarPendentes() {
        uploadRepository.findAllByStatusOrderByHorario(StatusUpload.CALCULANDO)
                .forEach(upload -> agendar(upload.getId(), upload.getIdentificadorResponsavel()));
    }

    @PreDestroy
    public void encerrar() {
        executor.shutdownNow();
    }

    private void agendar(Long idUpload, String identificadorResponsavel) {
        executor.execute(() -> processar(idUpload, identificadorResponsavel));
    }

    void processar(Long idUpload, String identificadorResponsavel) {
        // Ator da auditoria = quem enviou o upload, gravado nele; serve também à retomada, que não tem token.
        // Autenticação sem permissões: só identifica o ator, não autoriza nada.
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(identificadorResponsavel, null, List.of()));
        SecurityContextHolder.setContext(contexto);
        try {
            processamentoFolhaService.calcularUpload(idUpload);
        } catch (MotorCalculoException | RegraFolhaPagamentoException | ConflitoFolhaPagamentoException excecao) {
            registrarFalha(idUpload, excecao.getMessage());
        } catch (RuntimeException excecao) {
            LOGGER.error("Erro inesperado ao calcular o upload {}", idUpload, excecao);
            registrarFalha(idUpload, "Erro inesperado no cálculo (" + excecao.getClass().getSimpleName() + ").");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void registrarFalha(Long idUpload, String mensagem) {
        try {
            processamentoFolhaService.registrarFalhaCalculo(idUpload, mensagem);
        } catch (RuntimeException excecao) {
            LOGGER.error("Não foi possível marcar o upload {} como FALHO", idUpload, excecao);
        }
    }
}
