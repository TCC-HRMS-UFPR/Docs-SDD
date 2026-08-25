package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.Cargo;
import br.ufpr.hrms.modulo.colaboradores.DTO.CargoDTO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CargoMapper {
    CargoDTO toDto(Cargo cargo);
    Cargo toEntity(CargoDTO cargoDTO);
}