package br.ufpr.hrms.modulo.assistente;

import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Janela fixa de 1 minuto, 10 tentativas e uma chamada simultânea por usuário/instância. */
@Component
public class LimiteAssistente {
    private final Clock clock;
    private final Map<String, Janela> usuarios = new HashMap<>();
    public LimiteAssistente() { this(Clock.systemUTC()); }
    LimiteAssistente(Clock clock) { this.clock = clock; }
    private static final class Janela { long inicio; int total; boolean ocupado; Janela(long inicio) { this.inicio = inicio; } }
    public synchronized void iniciar(String usuario) {
        long agora = clock.millis();
        usuarios.entrySet().removeIf(e -> !e.getValue().ocupado && agora - e.getValue().inicio >= 60_000);
        var janela = usuarios.get(usuario);
        if (janela == null) {
            if (usuarios.size() >= 5000) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Assistente ocupado. Tente novamente em um minuto.");
            janela = new Janela(agora);
            usuarios.put(usuario, janela);
        }
        if (janela.ocupado) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "Sua consulta anterior ainda está em andamento. Aguarde a resposta antes de enviar outra.");
        if (janela.total >= 10)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Limite de 10 consultas por minuto atingido. Aguarde um minuto.");
        janela.total++;
        janela.ocupado = true;
    }
    public synchronized void concluir(String usuario) { if (usuarios.containsKey(usuario)) usuarios.get(usuario).ocupado = false; }
}
