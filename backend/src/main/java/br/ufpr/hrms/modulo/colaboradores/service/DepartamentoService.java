package br.ufpr.hrms.modulo.colaboradores.service;


import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import br.ufpr.hrms.modulo.colaboradores.repository.DepartamentoRepository; 
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DepartamentoService {

    private final DepartamentoRepository repository;
    private final DepartamentoMapper mapper;

    public DepartamentoService(DepartamentoRepository repository, DepartamentoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<DepartamentoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public DepartamentoDTO buscarPorId(Long id) {
        Departamento departamento = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Departamento não encontrado"));
        return mapper.toDto(departamento);
    }

    public DepartamentoDTO criar(DepartamentoDTO dto) {
        Departamento departamento = mapper.toEntity(dto);
        return mapper.toDto(repository.save(departamento));
    }

    public DepartamentoDTO atualizar(Long id, DepartamentoDTO dto) {
        Departamento existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Departamento não encontrado"));
        
        existente.setNomeDepartamento(dto.nomeDepartamento());
        existente.setCentroCusto(dto.centroCusto());
        
        return mapper.toDto(repository.save(existente));
    }
}