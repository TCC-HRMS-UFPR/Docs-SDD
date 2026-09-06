package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.Empresa;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EmpresaMapper {
    EmpresaDTO toDto(Empresa empresa);

    @Mapping(target = "estabelecimentos", ignore = true)
    Empresa toEntity(EmpresaDTO dto);
}
