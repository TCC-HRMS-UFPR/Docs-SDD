package br.ufpr.hrms.modulo.folha_pagamento.service;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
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
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;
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
    // Roda na thread da requisição: o contexto de segurança (token de quem enviou) segue para o cálculo,
    // e a auditoria registra o mesmo ator do envio.
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoRegistrarUpload(UploadRegistradoEvent evento) {
        executor.execute(new DelegatingSecurityContextRunnable(() -> processar(evento.idUpload())));
    }

    // Retomada automática dos uploads interrompidos por um reinício. Sem token, o ator da auditoria é a conta
    // do responsável (identidadeId = "sub", o mesmo ator do envio); sem conta vinculada, "colaborador-{id}".
    @EventListener(ApplicationReadyEvent.class)
    public void retomarPendentes() {
        uploadRepository.findAllByStatusOrderByHorario(StatusUpload.CALCULANDO).forEach(upload -> {
            Colaborador responsavel = upload.getColaboradorResponsavel();
            String ator = responsavel.getIdentidadeId() != null
                    ? responsavel.getIdentidadeId()
                    : ColaboradorAutenticadoResolver.PREFIXO_USERNAME + responsavel.getId();
            Long idUpload = upload.getId();
            executor.execute(() -> processarComoAtor(idUpload, ator));
        });
    }

    @PreDestroy
    public void encerrar() {
        executor.shutdownNow();
    }

    // Autenticação sem permissões: só identifica o ator da auditoria, não autoriza nada.
    private void processarComoAtor(Long idUpload, String ator) {
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(ator, null, List.of()));
        SecurityContextHolder.setContext(contexto);
        try {
            processar(idUpload);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    void processar(Long idUpload) {
        try {
            processamentoFolhaService.calcularUpload(idUpload);
        } catch (MotorCalculoException | RegraFolhaPagamentoException | ConflitoFolhaPagamentoException excecao) {
            registrarFalha(idUpload, excecao.getMessage());
        } catch (RuntimeException excecao) {
            LOGGER.error("Erro inesperado ao calcular o upload {}", idUpload, excecao);
            registrarFalha(idUpload, "Erro inesperado no cálculo (" + excecao.getClass().getSimpleName() + ").");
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
