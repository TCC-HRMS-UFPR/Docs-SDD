package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EstabelecimentoMapper {
    @Mapping(target = "empresaId", source = "empresa.id")
    EstabelecimentoDTO toDto(Estabelecimento estabelecimento);

    @Mapping(target = "empresa", ignore = true)
    @Mapping(target = "departamentos", ignore = true)
    Estabelecimento toEntity(EstabelecimentoDTO dto);
}
