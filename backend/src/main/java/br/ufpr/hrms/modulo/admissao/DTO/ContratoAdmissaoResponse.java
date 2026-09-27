package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.StatusContrato;
import br.ufpr.hrms.modulo.colaboradores.model.TipoContrato;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ContratoAdmissaoResponse(
        Long id,
        String matricula,
        TipoContrato tipoContrato,
        LocalDate dataAdmissao,
        LocalDate dataTerminoPrevista,
        BigDecimal remuneracaoAtual,
        Boolean clausulaAssecuratoria,
        StatusContrato status,
        Long cargoId,
        Long departamentoId,
        Long jornadaTrabalhoId,
        List<RubricaContratoAdmissaoResponse> rubricas
) {
}
