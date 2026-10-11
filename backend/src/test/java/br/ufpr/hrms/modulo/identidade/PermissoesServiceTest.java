package br.ufpr.hrms.modulo.identidade;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PermissoesServiceTest {
    @Mock IdentidadeGateway identidade;
    @Mock ColaboradorRepository colaboradores;
    @Mock AuditoriaService auditoria;
    @InjectMocks PermissoesService service;

    private IdentidadeGateway.Grupo grupo(String nome) { return new IdentidadeGateway.Grupo(nome + "-id", nome, "/" + nome); }
    private void gestor() {
        when(identidade.usuarioPorId("ator-id")).thenReturn(new IdentidadeGateway.Usuario("ator-id", "gestor_rh", true));
        when(identidade.grupos("ator-id")).thenReturn(List.of(grupo("GESTOR_RH")));
    }
    private void alvo(String id, List<IdentidadeGateway.Grupo> grupos) {
        var colaborador = mock(Colaborador.class);
        when(colaborador.getStatus()).thenReturn(StatusColaborador.ATIVO);
        when(colaborador.getId()).thenReturn(7L);
        when(colaboradores.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(identidade.usuarioPorUsername("colaborador-7")).thenReturn(new IdentidadeGateway.Usuario(id, "colaborador-7", true));
        when(identidade.grupos(id)).thenReturn(grupos);
    }
    @ParameterizedTest
    @ValueSource(strings = {"GESTOR_RH", "ADMIN", "FUNCIONARIO", "manage-users", "realm-admin", "", "gestor"})
    void rejeitaPerfisForaDaListaAntesDeConsultarIdentidade(String perfil) {
        assertThrows(AccessDeniedException.class, () -> service.alterar(7L, perfil, true, "ator-id"));
        verifyNoInteractions(identidade, colaboradores, auditoria);
    }
    @Test
    void naoAceitaRoleAntigaNoTokenSeGestorFoiRevogado() {
        when(identidade.usuarioPorId("ator-id")).thenReturn(new IdentidadeGateway.Usuario("ator-id", "gestor_rh", true));
        when(identidade.grupos("ator-id")).thenReturn(List.of(grupo("FUNCIONARIO")));
        assertThrows(AccessDeniedException.class, () -> service.alterar(7L, "GESTOR", true, "ator-id"));
        verifyNoInteractions(colaboradores, auditoria);
    }
    @Test
    void falhaFechadaQuandoKeycloakEstaIndisponivel() {
        when(identidade.usuarioPorId("ator-id")).thenThrow(new IdentidadeIndisponivelException());
        assertThrows(IdentidadeIndisponivelException.class, () -> service.alterar(7L, "GESTOR", true, "ator-id"));
        verifyNoInteractions(colaboradores, auditoria);
    }
    @Test
    void impedeAutoalteracao() {
        gestor();
        var colaborador = mock(Colaborador.class);
        when(colaborador.getStatus()).thenReturn(StatusColaborador.ATIVO); when(colaborador.getId()).thenReturn(7L);
        when(colaboradores.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(identidade.usuarioPorUsername("colaborador-7")).thenReturn(new IdentidadeGateway.Usuario("ator-id", "colaborador-7", true));
        assertThrows(AccessDeniedException.class, () -> service.alterar(7L, "GESTOR", true, "ator-id"));
        verify(identidade, never()).atribuirGrupo(any(), any());
    }
    @ParameterizedTest
    @ValueSource(strings = {"GESTOR_RH", "ADMIN"})
    void protegeContasPrivilegiadas(String perfil) {
        gestor(); alvo("alvo-id", List.of(grupo("FUNCIONARIO"), grupo(perfil)));
        assertThrows(AccessDeniedException.class, () -> service.alterar(7L, "FUNCIONARIO_RH", false, "ator-id"));
        verify(identidade, never()).removerGrupo(any(), any());
    }
    @Test
    void exigePerfilBaseParaImpedirRemocaoDoUnicoAcesso() {
        gestor(); alvo("alvo-id", List.of(grupo("GESTOR")));
        assertThrows(AccessDeniedException.class, () -> service.alterar(7L, "GESTOR", false, "ator-id"));
    }
    @Test
    void alteraGrupoPermitidoEncerraSessoesEAudita() {
        gestor(); alvo("alvo-id", List.of(grupo("FUNCIONARIO")));
        when(identidade.grupo("GESTOR")).thenReturn(grupo("GESTOR"));
        service.alterar(7L, "GESTOR", true, "ator-id");
        var ordem = inOrder(identidade, auditoria);
        ordem.verify(identidade).atribuirGrupo("alvo-id", "GESTOR-id");
        ordem.verify(identidade).encerrarSessoes("alvo-id");
        ordem.verify(auditoria).registrar("ATRIBUIR_PERFIL_GESTOR", "Colaborador", 7L);
    }
    @Test
    void repeticaoIdempotenteAindaEncerraSessoes() {
        gestor(); alvo("alvo-id", List.of(grupo("FUNCIONARIO"), grupo("GESTOR")));
        service.alterar(7L, "GESTOR", true, "ator-id");
        verify(identidade, never()).atribuirGrupo(any(), any()); verify(identidade).encerrarSessoes("alvo-id");
    }
    @Test
    void removeSomenteGrupoSolicitadoPreservandoPerfilBase() {
        gestor(); alvo("alvo-id", List.of(grupo("FUNCIONARIO"), grupo("FUNCIONARIO_RH")));
        when(identidade.grupo("FUNCIONARIO_RH")).thenReturn(grupo("FUNCIONARIO_RH"));
        service.alterar(7L, "FUNCIONARIO_RH", false, "ator-id");
        verify(identidade).removerGrupo("alvo-id", "FUNCIONARIO_RH-id");
        verify(identidade, never()).removerGrupo("alvo-id", "FUNCIONARIO-id");
    }
}
