package br.ufpr.hrms.modulo.colaboradores.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.ufpr.hrms.modulo.auditoria.service.AuditoriaService;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.documentos.service.CompensacaoDocumentoService;
import br.ufpr.hrms.modulo.documentos.storage.ArmazenamentoDocumento;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class FotoColaboradorServiceTest {

    @Mock
    private ColaboradorRepository colaboradores;

    @Mock
    private ArmazenamentoDocumento armazenamento;

    @Mock
    private CompensacaoDocumentoService compensacao;

    @Mock
    private AuditoriaService auditoria;

    @InjectMocks
    private FotoColaboradorService service;

    @Test
    void acceptsOnlyJpegOrPngUpToTwoMebibytes() {
        assertStatus(() -> service.enviar(7L, arquivo(new byte[0]), "\"0\""), HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.enviar(7L, arquivo(new byte[2 * 1024 * 1024 + 1]), "\"0\""), HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.enviar(7L, arquivo("não é uma imagem".getBytes()), "\"0\""), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(colaboradores, armazenamento);
    }

    @Test
    void refusesChangesAndReadsBasedOnAStalePhotoVersion() throws IOException {
        Colaborador colaborador = colaboradorComFoto("versao-atual");
        when(colaboradores.findByIdForUpdate(7L)).thenReturn(Optional.of(colaborador));
        when(colaboradores.findById(7L)).thenReturn(Optional.of(colaborador));

        assertStatus(() -> service.enviar(7L, arquivo(pngValido()), "\"versao-antiga\""), HttpStatus.PRECONDITION_FAILED);
        assertStatus(() -> service.remover(7L, "\"versao-antiga\""), HttpStatus.PRECONDITION_FAILED);
        assertStatus(() -> service.obter(7L, "versao-antiga"), HttpStatus.PRECONDITION_FAILED);
        verifyNoInteractions(armazenamento);
    }

    private static void assertStatus(org.assertj.core.api.ThrowableAssert.ThrowingCallable chamada, HttpStatus status) {
        assertThatThrownBy(chamada).isInstanceOfSatisfying(ResponseStatusException.class,
                excecao -> assertThat(excecao.getStatusCode()).isEqualTo(status));
    }

    private static MockMultipartFile arquivo(byte[] conteudo) {
        return new MockMultipartFile("arquivo", "foto.png", "image/png", conteudo);
    }

    private static byte[] pngValido() throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB), "png", saida);
        return saida.toByteArray();
    }

    private static Colaborador colaboradorComFoto(String versao) {
        Colaborador colaborador = new Colaborador("Maria de Souza", "11144477735", LocalDate.of(1995, 6, 15),
                Sexo.FEMININO, EstadoCivil.SOLTEIRO, "01001000", "Praça da Sé", "100", null, "Sé", "São Paulo", "SP");
        colaborador.efetivar();
        colaborador.atualizarFoto("fotos/7.png", "checksum-atual", 10L, versao);
        return colaborador;
    }
}
