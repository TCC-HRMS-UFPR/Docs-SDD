package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.DTO.DepartamentoDTO;
import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface DepartamentoMapper {
    DepartamentoDTO toDto(Departamento departamento);
    Departamento toEntity(DepartamentoDTO dto);
}