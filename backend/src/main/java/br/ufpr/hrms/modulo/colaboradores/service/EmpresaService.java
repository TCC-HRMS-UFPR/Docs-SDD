package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.CnpjJaCadastradoException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.EmpresaDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.EmpresaMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import br.ufpr.hrms.modulo.colaboradores.repository.EmpresaRepository;
import br.ufpr.hrms.modulo.colaboradores.validation.Cnpj;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class EmpresaService {

    private final EmpresaRepository repository;
    private final EmpresaMapper mapper;

    public EmpresaService(EmpresaRepository repository, EmpresaMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<EmpresaDTO> listarTodos() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public EmpresaDTO buscarPorId(Long id) {
        return mapper.toDto(buscarEntidade(id));
    }

    public EmpresaDTO criar(EmpresaDTO dto) {
        String cnpj = Cnpj.normalizar(dto.cnpjPrincipal());
        if (repository.existsByCnpjPrincipal(cnpj)) {
            throw new CnpjJaCadastradoException("uma empresa");
        }
        Empresa empresa = mapper.toEntity(dto);
        empresa.setCnpjPrincipal(cnpj);
        return mapper.toDto(repository.save(empresa));
    }

    public EmpresaDTO atualizar(Long id, EmpresaDTO dto) {
        Empresa empresa = buscarEntidade(id);
        String cnpj = Cnpj.normalizar(dto.cnpjPrincipal());
        if (repository.existsByCnpjPrincipalAndIdNot(cnpj, id)) {
            throw new CnpjJaCadastradoException("uma empresa");
        }
        empresa.setRazaoSocial(dto.razaoSocial());
        empresa.setCnpjPrincipal(cnpj);
        empresa.setEnquadramentoTributario(dto.enquadramentoTributario());
        empresa.setAliquotaRat(dto.aliquotaRat());
        empresa.setFatorFap(dto.fatorFap());
        return mapper.toDto(repository.save(empresa));
    }

    private Empresa buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Empresa"));
    }
}
