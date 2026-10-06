package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoMapper;
import br.ufpr.hrms.exception.FaixaSalarialInvalidaException;
import br.ufpr.hrms.exception.RecursoNaoEncontradoException;
import br.ufpr.hrms.modulo.colaboradores.exception.CargoComContratoAtivoException;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import br.ufpr.hrms.modulo.colaboradores.repository.ContratoTrabalhoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CargoService {

    private final CargoRepository repository;
    private final ContratoTrabalhoRepository contratoTrabalhoRepository;
    private final CargoMapper mapper;

    public CargoService(
            CargoRepository repository,
            ContratoTrabalhoRepository contratoTrabalhoRepository,
            CargoMapper mapper
    ) {
        this.repository = repository;
        this.contratoTrabalhoRepository = contratoTrabalhoRepository;
        this.mapper = mapper;
    }

    public List<CargoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public CargoDTO buscarPorId(Long id) {
        Cargo cargo = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo"));
        return mapper.toDto(cargo);
    }

    public CargoDTO criar(CargoDTO dto) {
        validarFaixaSalarial(dto);
        Cargo cargo = mapper.toEntity(dto);
        if (cargo.getAtivo() == null) {
            cargo.setAtivo(true);
        }
        cargo = repository.save(cargo);
        return mapper.toDto(cargo);
    }

    public CargoDTO atualizar(Long id, CargoDTO dto) {
        Cargo cargoExistente = repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cargo"));

        validarFaixaSalarial(dto);
        if (Boolean.TRUE.equals(cargoExistente.getAtivo())
                && !Boolean.TRUE.equals(dto.ativo())
                && contratoTrabalhoRepository.existsByCargoIdAndStatus(id, StatusContrato.ATIVO)) {
            throw new CargoComContratoAtivoException();
        }
        cargoExistente.setTitulo(dto.titulo());
        cargoExistente.setCbo(dto.cbo());
        cargoExistente.setPisoSalarial(dto.pisoSalarial());
        cargoExistente.setTetoSalarial(dto.tetoSalarial());
        if (dto.ativo() != null) {
            cargoExistente.setAtivo(dto.ativo());
        }

        return mapper.toDto(repository.save(cargoExistente));
    }

    private void validarFaixaSalarial(CargoDTO dto) {
        if (dto.tetoSalarial().compareTo(dto.pisoSalarial()) <= 0) {
            throw new FaixaSalarialInvalidaException();
        }
    }
}
