package br.ufpr.hrms.modulo.colaboradores.controller;

import br.ufpr.hrms.modulo.colaboradores.service.FotoColaboradorService;
import br.ufpr.hrms.modulo.colaboradores.service.FotoColaboradorService.FotoAtual;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/colaboradores/{id}/foto")
public class FotoColaboradorController {
    private final FotoColaboradorService fotos;

    public FotoColaboradorController(FotoColaboradorService fotos) {
        this.fotos = fotos;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO', 'GESTOR', 'FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<byte[]> obter(@PathVariable Long id, @RequestParam(required = false) String versao) {
        byte[] imagem = fotos.obter(id, versao);
        return ResponseEntity.status(imagem == null ? 204 : 200)
                .header(HttpHeaders.CACHE_CONTROL, "no-store, private")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.IMAGE_PNG).body(imagem);
    }

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<FotoAtual> enviar(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
                                          @RequestHeader(HttpHeaders.IF_MATCH) String versao) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store, private")
                .body(fotos.enviar(id, arquivo, versao));
    }

    @DeleteMapping
    @PreAuthorize("hasAnyRole('FUNCIONARIO_RH', 'GESTOR_RH')")
    public ResponseEntity<Void> remover(@PathVariable Long id, @RequestHeader(HttpHeaders.IF_MATCH) String versao) {
        fotos.remover(id, versao);
        return ResponseEntity.noContent().build();
    }
}
