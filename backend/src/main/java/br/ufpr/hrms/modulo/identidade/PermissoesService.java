package br.ufpr.hrms.modulo.identidade;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import java.util.List;
import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissoesService {
    private static final Set<String> DELEGAVEIS = Set.of("GESTOR", "FUNCIONARIO_RH");
    private static final List<String> PERFIS = List.of("FUNCIONARIO", "GESTOR", "FUNCIONARIO_RH", "GESTOR_RH", "ADMIN");
    private final IdentidadeGateway identidade;
    private final ColaboradorRepository colaboradores;
    private final AuditoriaService auditoria;

    public record PerfisColaborador(Long colaboradorId, List<String> perfisDiretos,
                                    List<String> perfisEfetivos, List<String> perfisAdministraveis, boolean podeAlterar) { }

    public PermissoesService(IdentidadeGateway identidade, ColaboradorRepository colaboradores, AuditoriaService auditoria) {
        this.identidade = identidade;
        this.colaboradores = colaboradores;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public PerfisColaborador consultar(Long colaboradorId, String atorId) {
        validarGestorAtual(atorId);
        Colaborador colaborador = ativo(colaboradores.findById(colaboradorId).orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador")));
        var usuario = usuario(colaborador.getId());
        return resposta(colaboradorId, usuario.id(), atorId, identidade.grupos(usuario.id()));
    }

    @Transactional
    public PerfisColaborador alterar(Long colaboradorId, String perfil, boolean atribuir, String atorId) {
        if (!DELEGAVEIS.contains(perfil)) throw new AccessDeniedException("Perfil não delegável.");
        validarGestorAtual(atorId);
        Colaborador colaborador = ativo(colaboradores.findByIdForUpdate(colaboradorId).orElseThrow(() -> new RecursoNaoEncontradoException("Colaborador")));
        var usuario = usuario(colaborador.getId());
        List<IdentidadeGateway.Grupo> grupos = identidade.grupos(usuario.id());
        if (!resposta(colaboradorId, usuario.id(), atorId, grupos).podeAlterar()) {
            throw new AccessDeniedException("Esta conta não pode ser alterada pelo RH.");
        }
        boolean possui = possui(grupos, perfil);
        if (possui != atribuir) {
            var grupo = identidade.grupo(perfil);
            if (atribuir) identidade.atribuirGrupo(usuario.id(), grupo.id());
            else identidade.removerGrupo(usuario.id(), grupo.id());
        }
        // Repetir a operação também repete a revogação, caso uma tentativa anterior tenha falhado após a mudança.
        identidade.encerrarSessoes(usuario.id());
        auditoria.registrar((atribuir ? "ATRIBUIR_PERFIL_" : "REMOVER_PERFIL_") + perfil, "Colaborador", colaboradorId);
        return resposta(colaboradorId, usuario.id(), atorId, identidade.grupos(usuario.id()));
    }

    private void validarGestorAtual(String atorId) {
        var ator = identidade.usuarioPorId(atorId);
        if (ator == null || !Boolean.TRUE.equals(ator.enabled()) || ator.username().startsWith("service-account-")
                || !possui(identidade.grupos(atorId), "GESTOR_RH")) {
            throw new AccessDeniedException("A permissão atual não autoriza administrar perfis.");
        }
    }
    private Colaborador ativo(Colaborador colaborador) {
        if (colaborador.getStatus() != StatusColaborador.ATIVO) throw new RecursoNaoEncontradoException("Colaborador ativo");
        return colaborador;
    }
    private IdentidadeGateway.Usuario usuario(Long id) {
        var usuario = identidade.usuarioPorUsername("colaborador-" + id);
        if (usuario == null || !Boolean.TRUE.equals(usuario.enabled())) throw new IdentidadeIndisponivelException();
        return usuario;
    }
    private PerfisColaborador resposta(Long id, String usuarioId, String atorId, List<IdentidadeGateway.Grupo> grupos) {
        List<String> diretos = PERFIS.stream().filter(p -> possui(grupos, p)).toList();
        List<String> efetivos = PERFIS.stream().filter(p -> diretos.contains(p)
                || (p.equals("FUNCIONARIO") && diretos.stream().anyMatch(d -> !d.equals("ADMIN")))
                || (diretos.contains("GESTOR_RH") && DELEGAVEIS.contains(p))).toList();
        boolean podeAlterar = !usuarioId.equals(atorId) && possui(grupos, "FUNCIONARIO")
                && !possui(grupos, "GESTOR_RH") && !possui(grupos, "ADMIN");
        return new PerfisColaborador(id, diretos, efetivos, DELEGAVEIS.stream().sorted().toList(), podeAlterar);
    }
    private boolean possui(List<IdentidadeGateway.Grupo> grupos, String perfil) {
        return grupos.stream().anyMatch(g -> perfil.equals(g.name()) && ("/" + perfil).equals(g.path()));
    }
}
