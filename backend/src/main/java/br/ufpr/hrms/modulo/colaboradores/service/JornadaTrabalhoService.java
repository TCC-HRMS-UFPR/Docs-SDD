package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.DTO.JornadaTrabalhoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.JornadaTrabalhoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import br.ufpr.hrms.modulo.colaboradores.repository.JornadaTrabalhoRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class JornadaTrabalhoService {

    private final JornadaTrabalhoRepository repository;
    private final JornadaTrabalhoMapper mapper;

    public JornadaTrabalhoService(JornadaTrabalhoRepository repository, JornadaTrabalhoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<JornadaTrabalhoDTO> listarTodos() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public JornadaTrabalhoDTO buscarPorId(Long id) {
        return mapper.toDto(buscarEntidade(id));
    }

    public JornadaTrabalhoDTO criar(JornadaTrabalhoDTO dto) {
        JornadaTrabalho jornada = mapper.toEntity(dto);
        if (jornada.getAtivo() == null) {
            jornada.setAtivo(true);
        }
        return mapper.toDto(repository.save(jornada));
    }

    public JornadaTrabalhoDTO atualizar(Long id, JornadaTrabalhoDTO dto) {
        JornadaTrabalho jornada = buscarEntidade(id);
        jornada.setDescricao(dto.descricao());
        jornada.setHorasSemanais(dto.horasSemanais());
        jornada.setHorasMensais(dto.horasMensais());
        if (dto.ativo() != null) {
            jornada.setAtivo(dto.ativo());
        }
        return mapper.toDto(repository.save(jornada));
    }

    private JornadaTrabalho buscarEntidade(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Jornada"));
    }
}
