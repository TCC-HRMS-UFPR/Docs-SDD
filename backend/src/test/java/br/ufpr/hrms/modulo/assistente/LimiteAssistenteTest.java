package br.ufpr.hrms.modulo.assistente;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class LimiteAssistenteTest {
    @Test void limitaSimultaneidadeTentativasIsolaUsuariosEExpiraJanela() {
        var clock = mock(Clock.class);
        when(clock.millis()).thenReturn(1000L);
        var limite = new LimiteAssistente(clock);
        limite.iniciar("a");
        assertThatThrownBy(() -> limite.iniciar("a")).hasMessageContaining("429");
        limite.iniciar("b"); limite.concluir("b"); limite.concluir("a");
        for (int i = 0; i < 9; i++) { limite.iniciar("a"); limite.concluir("a"); }
        assertThatThrownBy(() -> limite.iniciar("a")).hasMessageContaining("429");
        when(clock.millis()).thenReturn(61000L);
        limite.iniciar("a"); limite.concluir("a");
    }
}
