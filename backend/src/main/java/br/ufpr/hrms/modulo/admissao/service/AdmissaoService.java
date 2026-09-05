package br.ufpr.hrms.modulo.admissao.service;

import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.validation.DocumentoNormalizador;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdmissaoService {

    private final ColaboradorRepository colaboradorRepository;

    public AdmissaoService(ColaboradorRepository colaboradorRepository) {
        this.colaboradorRepository = colaboradorRepository;
    }

    @Transactional
    public AdmissaoCriadaResponse iniciar(CriarAdmissaoRequest request) {
        String cpf = DocumentoNormalizador.apenasDigitos(request.cpf());

        if (colaboradorRepository.existsByCpf(cpf)) {
            throw new CpfJaCadastradoException();
        }

        Colaborador colaborador = new Colaborador(
                request.nomeCompleto().trim(),
                cpf,
                request.dataNascimento(),
                request.sexo(),
                request.estadoCivil(),
                DocumentoNormalizador.apenasDigitos(request.cep()),
                request.logradouro().trim(),
                request.numero().trim(),
                normalizarOpcional(request.complemento()),
                request.bairro().trim(),
                request.cidade().trim(),
                DocumentoNormalizador.uf(request.uf())
        );

        Colaborador salvo = colaboradorRepository.saveAndFlush(colaborador);
        return new AdmissaoCriadaResponse(salvo.getId(), salvo.getStatus());
    }

    @Transactional(readOnly = true)
    public DisponibilidadeCpfResponse verificarDisponibilidadeCpf(String cpf) {
        String cpfNormalizado = DocumentoNormalizador.apenasDigitos(cpf);
        return new DisponibilidadeCpfResponse(!colaboradorRepository.existsByCpf(cpfNormalizado));
    }

    private String normalizarOpcional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
