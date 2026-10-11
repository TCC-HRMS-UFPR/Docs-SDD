package br.ufpr.hrms.modulo.identidade;

import java.util.List;
import java.util.function.Supplier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class KeycloakIdentidadeGateway implements IdentidadeGateway {
    private final KeycloakAdminClient admin;
    public KeycloakIdentidadeGateway(KeycloakAdminClient admin) { this.admin = admin; }

    private RestClient api() {
        String token = admin.token();
        return admin.restClient().mutate().defaultHeaders(h -> h.setBearerAuth(token)).build();
    }
    private <T> T executar(Supplier<T> operation) {
        try { return operation.get(); }
        catch (RuntimeException e) { throw new IdentidadeIndisponivelException(); }
    }
    private String path() { return "/admin/realms/" + admin.realm(); }

    @Override
    public Usuario usuarioPorUsername(String username) {
        return executar(() -> {
            List<Usuario> usuarios = api().get().uri(b -> b.path(path() + "/users")
                    .queryParam("username", username).queryParam("exact", true).build())
                    .retrieve().body(new ParameterizedTypeReference<List<Usuario>>() { });
            if (usuarios == null) throw new IdentidadeIndisponivelException();
            return usuarios.stream().filter(u -> username.equals(u.username())).findFirst().orElse(null);
        });
    }
    @Override
    public Usuario usuarioPorId(String id) {
        return executar(() -> api().get().uri(path() + "/users/{id}", id).retrieve().body(Usuario.class));
    }
    @Override
    public List<Grupo> grupos(String id) {
        return executar(() -> {
            List<Grupo> grupos = api().get().uri(b -> b.path(path() + "/users/{id}/groups")
                    .queryParam("max", 100).queryParam("briefRepresentation", true).build(id))
                    .retrieve().body(new ParameterizedTypeReference<List<Grupo>>() { });
            if (grupos == null || grupos.size() == 100) throw new IdentidadeIndisponivelException();
            return grupos;
        });
    }
    @Override
    public Grupo grupo(String nome) {
        return executar(() -> {
            List<Grupo> grupos = api().get().uri(b -> b.path(path() + "/groups")
                    .queryParam("search", nome).queryParam("exact", true).build())
                    .retrieve().body(new ParameterizedTypeReference<List<Grupo>>() { });
            if (grupos == null) throw new IdentidadeIndisponivelException();
            return grupos.stream().filter(g -> nome.equals(g.name()) && ("/" + nome).equals(g.path()))
                    .findFirst().orElseThrow(IdentidadeIndisponivelException::new);
        });
    }
    @Override
    public List<Credencial> credenciais(String id) {
        return executar(() -> {
            List<Credencial> credenciais = api().get().uri(path() + "/users/{id}/credentials", id)
                    .retrieve().body(new ParameterizedTypeReference<List<Credencial>>() { });
            if (credenciais == null) throw new IdentidadeIndisponivelException();
            return credenciais;
        });
    }
    @Override
    public void atribuirGrupo(String id, String grupoId) {
        executar(() -> api().put().uri(path() + "/users/{id}/groups/{grupoId}", id, grupoId)
                .retrieve().toBodilessEntity());
    }
    @Override
    public void removerGrupo(String id, String grupoId) {
        executar(() -> api().delete().uri(path() + "/users/{id}/groups/{grupoId}", id, grupoId)
                .retrieve().toBodilessEntity());
    }
    @Override
    public void encerrarSessoes(String id) {
        executar(() -> api().post().uri(path() + "/users/{id}/logout", id).retrieve().toBodilessEntity());
    }
}
