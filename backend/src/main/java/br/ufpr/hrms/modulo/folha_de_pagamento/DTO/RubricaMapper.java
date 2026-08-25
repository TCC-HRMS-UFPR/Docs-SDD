package br.ufpr.hrms.modulo.folha_de_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_de_pagamento.DTO.RubricaDTO;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.Rubrica;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RubricaMapper {
    RubricaDTO toDto(Rubrica rubrica);
    Rubrica toEntity(RubricaDTO dto);
}