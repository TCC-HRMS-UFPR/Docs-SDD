package br.ufpr.hrms.modulo.colaboradores.service;


import br.ufpr.hrms.exception.HierarquiaDepartamentoInvalidaException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Colaborador;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import br.ufpr.hrms.modulo.colaboradores.repository.ColaboradorRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartamentoService {

    private final DepartamentoRepository repository;
    private final EstabelecimentoRepository estabelecimentoRepository;
    private final ColaboradorRepository colaboradorRepository;
    private final DepartamentoMapper mapper;

    public DepartamentoService(
            DepartamentoRepository repository,
            EstabelecimentoRepository estabelecimentoRepository,
            ColaboradorRepository colaboradorRepository,
            DepartamentoMapper mapper
    ) {
        this.repository = repository;
        this.estabelecimentoRepository = estabelecimentoRepository;
        this.colaboradorRepository = colaboradorRepository;
        this.mapper = mapper;
    }

    public List<DepartamentoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public DepartamentoDTO buscarPorId(Long id) {
        Departamento departamento = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento"));
        return mapper.toDto(departamento);
    }

    @Transactional
    public DepartamentoDTO criar(DepartamentoDTO dto) {
        Departamento departamento = mapper.toEntity(dto);
        Estabelecimento estabelecimento = buscarEstabelecimento(dto.estabelecimentoId());
        departamento.setEstabelecimento(estabelecimento);
        departamento.setDepartamentoPai(buscarDepartamentoPai(dto.departamentoPaiId(), estabelecimento, null));
        departamento.setGestorResponsavel(buscarGestorResponsavel(dto.gestorResponsavelId()));
        return mapper.toDto(repository.save(departamento));
    }

    @Transactional
    public DepartamentoDTO atualizar(Long id, DepartamentoDTO dto) {
        Departamento existente = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento"));

        Estabelecimento estabelecimento = buscarEstabelecimento(dto.estabelecimentoId());
        validarFilhosNoMesmoEstabelecimento(existente.getId(), estabelecimento.getId());
        existente.setNomeDepartamento(dto.nomeDepartamento());
        existente.setCentroCusto(dto.centroCusto());
        existente.setEstabelecimento(estabelecimento);
        existente.setDepartamentoPai(buscarDepartamentoPai(dto.departamentoPaiId(), estabelecimento, existente.getId()));
        existente.setGestorResponsavel(buscarGestorResponsavel(dto.gestorResponsavelId()));

        return mapper.toDto(repository.save(existente));
    }

    private Estabelecimento buscarEstabelecimento(Long estabelecimentoId) {
        return estabelecimentoRepository.findById(estabelecimentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Estabelecimento"));
    }

    private Departamento buscarDepartamentoPai(
            Long departamentoPaiId,
            Estabelecimento estabelecimento,
            Long departamentoAtualId
    ) {
        if (departamentoPaiId == null) {
            return null;
        }

        Departamento departamentoPai = repository.findById(departamentoPaiId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento pai"));

        if (!Objects.equals(departamentoPai.getEstabelecimento().getId(), estabelecimento.getId())) {
            throw new HierarquiaDepartamentoInvalidaException(
                    "O departamento pai deve pertencer ao mesmo estabelecimento."
            );
        }

        validarAusenciaDeCiclo(departamentoAtualId, departamentoPai);
        return departamentoPai;
    }

    private void validarAusenciaDeCiclo(Long departamentoAtualId, Departamento departamentoPai) {
        if (departamentoAtualId == null) {
            return;
        }

        Departamento atual = departamentoPai;
        while (atual != null) {
            if (Objects.equals(atual.getId(), departamentoAtualId)) {
                throw new HierarquiaDepartamentoInvalidaException(
                        "Um departamento não pode ser pai de si mesmo nem de um de seus ancestrais."
                );
            }
            atual = atual.getDepartamentoPai();
        }
    }

    private void validarFilhosNoMesmoEstabelecimento(Long departamentoId, Long estabelecimentoId) {
        if (repository.existsByDepartamentoPaiIdAndEstabelecimentoIdNot(departamentoId, estabelecimentoId)) {
            throw new HierarquiaDepartamentoInvalidaException(
                    "Não é possível mudar o estabelecimento de um departamento que possui filhos em outro estabelecimento."
            );
        }
    }

    private Colaborador buscarGestorResponsavel(Long gestorResponsavelId) {
        if (gestorResponsavelId == null) {
            return null;
        }

        Colaborador gestorResponsavel = colaboradorRepository.findById(gestorResponsavelId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Gestor responsável"));

        if (gestorResponsavel.getStatus() != StatusColaborador.ATIVO) {
            throw new HierarquiaDepartamentoInvalidaException(
                    "O gestor responsável deve ser um colaborador ativo."
            );
        }

        return gestorResponsavel;
    }
}
