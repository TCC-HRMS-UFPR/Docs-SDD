package br.ufpr.hrms.modulo.identidade;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public interface IdentidadeGateway {
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usuario(String id, String username, Boolean enabled) { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Grupo(String id, String name, String path) { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Credencial(String id, String type, String userLabel, Long createdDate) { }

    Usuario usuarioPorUsername(String username);
    Usuario usuarioPorId(String id);
    List<Grupo> grupos(String usuarioId);
    Grupo grupo(String nome);
    List<Credencial> credenciais(String usuarioId);
    void atribuirGrupo(String usuarioId, String grupoId);
    void removerGrupo(String usuarioId, String grupoId);
    void encerrarSessoes(String usuarioId);
}
