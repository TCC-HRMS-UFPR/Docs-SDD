package br.ufpr.hrms.modulo.colaboradores.service;

import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoMapper;
import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.repository.CargoRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CargoService {

    private final CargoRepository repository;
    private final CargoMapper mapper;

    public CargoService(CargoRepository repository, CargoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<CargoDTO> listarTodos() {
        return repository.findAll().stream()
                .map(mapper::toDto)
                .collect(Collectors.toList());
    }

    public CargoDTO buscarPorId(Long id) {
        Cargo cargo = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cargo não encontrado")); // Tratar depois com @ControllerAdvice
        return mapper.toDto(cargo);
    }

    public CargoDTO criar(CargoDTO dto) {
        // Regra do Critério 1 da HU059: Teto tem que ser maior que Piso
        if (dto.tetoSalarial().compareTo(dto.pisoSalarial()) <= 0) {
            throw new IllegalArgumentException("O teto salarial deve ser maior que o piso salarial");
        }
        
        Cargo cargo = mapper.toEntity(dto);
        cargo = repository.save(cargo);
        return mapper.toDto(cargo);
    }

    public CargoDTO atualizar(Long id, CargoDTO dto) {
        Cargo cargoExistente = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cargo não encontrado"));
        
        cargoExistente.setTitulo(dto.titulo());
        cargoExistente.setCbo(dto.cbo());
        cargoExistente.setPisoSalarial(dto.pisoSalarial());
        cargoExistente.setTetoSalarial(dto.tetoSalarial());
        cargoExistente.setAtivo(dto.ativo());
        
        return mapper.toDto(repository.save(cargoExistente));
    }
}