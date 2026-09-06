package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.JornadaTrabalho;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface JornadaTrabalhoMapper {
    JornadaTrabalhoDTO toDto(JornadaTrabalho jornada);

    JornadaTrabalho toEntity(JornadaTrabalhoDTO dto);
}
