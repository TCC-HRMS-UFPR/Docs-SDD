package br.ufpr.hrms.modulo.admissao.service;

import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCriadaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.AdmissaoCanceladaResponse;
import br.ufpr.hrms.modulo.admissao.DTO.CriarAdmissaoRequest;
import br.ufpr.hrms.modulo.admissao.DTO.DisponibilidadeCpfResponse;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.admissao.exception.AdmissaoNaoCancelavelException;
import br.ufpr.hrms.modulo.admissao.exception.CpfJaCadastradoException;
import br.ufpr.hrms.modulo.admissao.validation.DocumentoNormalizador;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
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

        try {
            Colaborador salvo = colaboradorRepository.saveAndFlush(colaborador);
            return new AdmissaoCriadaResponse(salvo.getId(), salvo.getStatus());
        } catch (DataIntegrityViolationException exception) {
            if (violacaoDaConstraintCpf(exception)) {
                throw new CpfJaCadastradoException();
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public DisponibilidadeCpfResponse verificarDisponibilidadeCpf(String cpf) {
        String cpfNormalizado = DocumentoNormalizador.apenasDigitos(cpf);
        return new DisponibilidadeCpfResponse(!colaboradorRepository.existsByCpf(cpfNormalizado));
    }

    @Transactional
    public AdmissaoCanceladaResponse cancelar(Long id) {
        Colaborador colaborador = colaboradorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Admissão"));

        if (colaborador.getStatus() == StatusColaborador.CANCELADA) {
            return new AdmissaoCanceladaResponse(colaborador.getId(), colaborador.getStatus());
        }

        if (colaborador.getStatus() != StatusColaborador.ADMISSAO_EM_ANDAMENTO) {
            throw new AdmissaoNaoCancelavelException();
        }

        colaborador.marcarComoCancelada();
        Colaborador salvo = colaboradorRepository.save(colaborador);
        return new AdmissaoCanceladaResponse(salvo.getId(), salvo.getStatus());
    }

    private String normalizarOpcional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private boolean violacaoDaConstraintCpf(DataIntegrityViolationException exception) {
        Throwable causa = exception.getCause();

        while (causa != null) {
            if (causa instanceof ConstraintViolationException constraintViolation
                    && "uk_colaboradores_cpf".equals(constraintViolation.getConstraintName())) {
                return true;
            }
            causa = causa.getCause();
        }

        return false;
    }
}
