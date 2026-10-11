package br.ufpr.hrms.modulo.identidade;

import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class SegurancaContaService {
    private static final Set<String> METODOS = Set.of("otp", "webauthn", "webauthn-passwordless");
    private final IdentidadeGateway identidade;
    public SegurancaContaService(IdentidadeGateway identidade) { this.identidade = identidade; }

    public List<IdentidadeGateway.Credencial> consultar(String usuarioId) {
        var usuario = identidade.usuarioPorId(usuarioId);
        if (usuario == null || !Boolean.TRUE.equals(usuario.enabled()) || usuario.username().startsWith("service-account-")) {
            throw new AccessDeniedException("Conta indisponível.");
        }
        return identidade.credenciais(usuarioId).stream().filter(c -> METODOS.contains(c.type())).toList();
    }
}
