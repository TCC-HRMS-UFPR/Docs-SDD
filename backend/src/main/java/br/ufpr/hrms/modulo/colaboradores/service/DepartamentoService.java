package br.ufpr.hrms.modulo.colaboradores.service;


import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoMapper;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository; 
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DepartamentoService {

    private final DepartamentoRepository repository;
    private final EstabelecimentoRepository estabelecimentoRepository;
    private final DepartamentoMapper mapper;

    public DepartamentoService(
            DepartamentoRepository repository,
            EstabelecimentoRepository estabelecimentoRepository,
            DepartamentoMapper mapper
    ) {
        this.repository = repository;
        this.estabelecimentoRepository = estabelecimentoRepository;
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

    public DepartamentoDTO criar(DepartamentoDTO dto) {
        Departamento departamento = mapper.toEntity(dto);
        departamento.setEstabelecimento(buscarEstabelecimento(dto.estabelecimentoId()));
        return mapper.toDto(repository.save(departamento));
    }

    public DepartamentoDTO atualizar(Long id, DepartamentoDTO dto) {
        Departamento existente = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Departamento"));
        
        existente.setNomeDepartamento(dto.nomeDepartamento());
        existente.setCentroCusto(dto.centroCusto());
        existente.setEstabelecimento(buscarEstabelecimento(dto.estabelecimentoId()));
        
        return mapper.toDto(repository.save(existente));
    }

    private Estabelecimento buscarEstabelecimento(Long estabelecimentoId) {
        return estabelecimentoRepository.findById(estabelecimentoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Estabelecimento"));
    }
}
