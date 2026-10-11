package br.ufpr.hrms.modulo.identidade;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class SegurancaContaServiceTest {
    private final IdentidadeGateway gateway = mock(IdentidadeGateway.class);
    private final SegurancaContaService service = new SegurancaContaService(gateway);
    @Test
    void filtraMetodosSuportadosEConsultaSomenteContaAtual() {
        when(gateway.usuarioPorId("atual")).thenReturn(new IdentidadeGateway.Usuario("atual", "colaborador-1", true));
        when(gateway.credenciais("atual")).thenReturn(List.of(
                new IdentidadeGateway.Credencial("otp-id", "otp", "Telefone", 1L),
                new IdentidadeGateway.Credencial("password-id", "password", null, 1L),
                new IdentidadeGateway.Credencial("pk-id", "webauthn-passwordless", "Passkey", 1L)));
        assertEquals(List.of("otp", "webauthn-passwordless"), service.consultar("atual").stream().map(IdentidadeGateway.Credencial::type).toList());
        verify(gateway).credenciais("atual");
    }
    @Test
    void rejeitaContaDeServico() {
        when(gateway.usuarioPorId("service")).thenReturn(new IdentidadeGateway.Usuario("service", "service-account-admission", true));
        assertThrows(AccessDeniedException.class, () -> service.consultar("service"));
        verify(gateway, never()).credenciais(any());
    }
}
