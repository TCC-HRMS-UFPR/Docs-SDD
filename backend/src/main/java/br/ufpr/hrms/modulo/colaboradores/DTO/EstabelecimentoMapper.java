package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.DTO.EstabelecimentoDTO;
import br.ufpr.hrms.modulo.colaboradores.model.Estabelecimento;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EstabelecimentoMapper {
    EstabelecimentoDTO toDto(Estabelecimento estabelecimento);
    Estabelecimento toEntity(EstabelecimentoDTO dto);
}