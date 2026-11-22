package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoMapper;
import br.ufpr.hrms.exception.CnpjJaCadastradoException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import br.ufpr.hrms.modulo.colaboradores.repository.EmpresaRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.EstabelecimentoRepository;
import br.ufpr.hrms.modulo.colaboradores.validation.Cnpj;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EstabelecimentoService {

    private final EstabelecimentoRepository repository;
    private final EmpresaRepository empresaRepository;
    private final EstabelecimentoMapper mapper;

    public EstabelecimentoService(
            EstabelecimentoRepository repository,
            EmpresaRepository empresaRepository,
            EstabelecimentoMapper mapper
    ) {
        this.repository = repository;
        this.empresaRepository = empresaRepository;
        this.mapper = mapper;
    }

    public List<EstabelecimentoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public EstabelecimentoDTO buscarPorId(Long id) {
        Estabelecimento estabelecimento = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Estabelecimento"));
        return mapper.toDto(estabelecimento);
    }

    public EstabelecimentoDTO criar(EstabelecimentoDTO dto) {
        String cnpj = Cnpj.normalizar(dto.cnpj());
        if (repository.existsByCnpj(cnpj)) {
            throw new CnpjJaCadastradoException("um estabelecimento");
        }
        Estabelecimento estabelecimento = mapper.toEntity(dto);
        estabelecimento.setCnpj(cnpj);
        estabelecimento.setEmpresa(buscarEmpresa(dto.empresaId()));
        return mapper.toDto(repository.save(estabelecimento));
    }

    public EstabelecimentoDTO atualizar(Long id, EstabelecimentoDTO dto) {
        Estabelecimento existente = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Estabelecimento"));
        String cnpj = Cnpj.normalizar(dto.cnpj());
        if (repository.existsByCnpjAndIdNot(cnpj, id)) {
            throw new CnpjJaCadastradoException("um estabelecimento");
        }

        existente.setNomeEstabelecimento(dto.nomeEstabelecimento());
        existente.setCnpj(cnpj);
        existente.setEmpresa(buscarEmpresa(dto.empresaId()));
        
        return mapper.toDto(repository.save(existente));
    }

    private Empresa buscarEmpresa(Long empresaId) {
        return empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa"));
    }
}
