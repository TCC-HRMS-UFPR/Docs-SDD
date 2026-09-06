package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartamentoMapper {
    @Mapping(target = "estabelecimentoId", source = "estabelecimento.id")
    DepartamentoDTO toDto(Departamento departamento);

    @Mapping(target = "estabelecimento", ignore = true)
    Departamento toEntity(DepartamentoDTO dto);
}
