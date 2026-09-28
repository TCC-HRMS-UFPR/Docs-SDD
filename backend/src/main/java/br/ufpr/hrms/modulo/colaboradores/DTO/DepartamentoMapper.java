package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.Departamento;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DepartamentoMapper {
    @Mapping(target = "estabelecimentoId", source = "estabelecimento.id")
    @Mapping(target = "departamentoPaiId", source = "departamentoPai.id")
    @Mapping(target = "gestorResponsavelId", source = "gestorResponsavel.id")
    DepartamentoDTO toDto(Departamento departamento);

    @Mapping(target = "estabelecimento", ignore = true)
    @Mapping(target = "departamentoPai", ignore = true)
    @Mapping(target = "gestorResponsavel", ignore = true)
    Departamento toEntity(DepartamentoDTO dto);
}
