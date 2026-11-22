package br.ufpr.hrms.modulo.auditoria.service;

import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.identidade.IdentidadeGateway;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

// Nome do colaborador dono de cada conta registrada como ator (claim "sub").
// Conta ainda sem vínculo gravado: o username "colaborador-{id}" é consultado no Keycloak.
@Service
public class NomeAtorService {

    private static final String PREFIXO_USERNAME = "colaborador-";
    private static final Pattern UUID = Pattern.compile("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    private final ColaboradorRepository colaboradorRepository;
    private final IdentidadeGateway identidadeGateway;

    public NomeAtorService(ColaboradorRepository colaboradorRepository, IdentidadeGateway identidadeGateway) {
        this.colaboradorRepository = colaboradorRepository;
        this.identidadeGateway = identidadeGateway;
    }

    public Map<String, String> nomes(Collection<String> atores) {
        Map<String, String> nomes = new HashMap<>();
        colaboradorRepository.findAllByIdentidadeIdIn(atores)
                .forEach(colaborador -> nomes.put(colaborador.getIdentidadeId(), colaborador.getNomeCompleto()));
        for (String ator : atores) {
            if (ator != null && !nomes.containsKey(ator)) {
                idPeloUsername(usernameDaConta(ator))
                        .flatMap(colaboradorRepository::findById)
                        .map(Colaborador::getNomeCompleto)
                        .ifPresent(nome -> nomes.put(ator, nome));
            }
        }
        return nomes;
    }

    private String usernameDaConta(String ator) {
        if (ator.startsWith(PREFIXO_USERNAME)) {
            return ator;
        }
        if (!UUID.matcher(ator).matches()) {
            return null;
        }
        try {
            IdentidadeGateway.Usuario usuario = identidadeGateway.usuarioPorId(ator);
            return usuario == null ? null : usuario.username();
        } catch (RuntimeException excecao) {
            // Keycloak indisponível: a tela mostra o identificador da conta.
            return null;
        }
    }

    private static Optional<Long> idPeloUsername(String username) {
        if (username == null || !username.startsWith(PREFIXO_USERNAME)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Long.parseLong(username.substring(PREFIXO_USERNAME.length())));
        } catch (NumberFormatException excecao) {
            return Optional.empty();
        }
    }
}
