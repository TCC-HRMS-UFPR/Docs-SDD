package br.ufpr.hrms.modulo.folha_de_pagamento.service;

import br.ufpr.hrms.modulo.folha_de_pagamento.DTO.RubricaDTO;
import br.ufpr.hrms.modulo.folha_de_pagamento.DTO.RubricaMapper;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.repository.RubricaRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RubricaService {

    private final RubricaRepository repository;
    private final RubricaMapper mapper;

    public RubricaService(RubricaRepository repository, RubricaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<RubricaDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public RubricaDTO buscarPorId(Long id) {
        Rubrica rubrica = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Rubrica"));
        return mapper.toDto(rubrica);
    }

    public RubricaDTO criar(RubricaDTO dto) {
        Rubrica rubrica = mapper.toEntity(dto);
        if (rubrica.getAtivo() == null) {
            rubrica.setAtivo(true);
        }
        return mapper.toDto(repository.save(rubrica));
    }

    public RubricaDTO atualizar(Long id, RubricaDTO dto) {
        Rubrica existente = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Rubrica"));
        
        existente.setCodigoESocial(dto.codigoESocial());
        existente.setDescricao(dto.descricao());
        existente.setTipo(dto.tipo());
        existente.setTipoValor(dto.tipoValor());
        existente.setValorFixo(dto.valorFixo());
        existente.setPercentualSobreSalarioBase(dto.percentualSobreSalarioBase());
        existente.setFormulaCustomizada(dto.formulaCustomizada());
        existente.setIncideInss(dto.incideInss());
        existente.setIncideFgts(dto.incideFgts());
        existente.setIncideIrrf(dto.incideIrrf());
        
        if (dto.ativo() != null) {
            existente.setAtivo(dto.ativo());
        }
        
        return mapper.toDto(repository.save(existente));
    }
}
