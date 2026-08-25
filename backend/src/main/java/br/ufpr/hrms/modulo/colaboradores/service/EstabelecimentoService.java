package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EstabelecimentoService {

    private final EstabelecimentoRepository repository;
    private final EstabelecimentoMapper mapper;

    public EstabelecimentoService(EstabelecimentoRepository repository, EstabelecimentoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<EstabelecimentoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public EstabelecimentoDTO buscarPorId(Long id) {
        Estabelecimento estabelecimento = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estabelecimento não encontrado"));
        return mapper.toDto(estabelecimento);
    }

    public EstabelecimentoDTO criar(EstabelecimentoDTO dto) {
        Estabelecimento estabelecimento = mapper.toEntity(dto);
        return mapper.toDto(repository.save(estabelecimento));
    }

    public EstabelecimentoDTO atualizar(Long id, EstabelecimentoDTO dto) {
        Estabelecimento existente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Estabelecimento não encontrado"));
        
        existente.setNomeEstabelecimento(dto.nomeEstabelecimento());
        existente.setCnpj(dto.cnpj());
        
        return mapper.toDto(repository.save(existente));
    }
}