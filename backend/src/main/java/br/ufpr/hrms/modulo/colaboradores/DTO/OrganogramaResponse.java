package br.ufpr.hrms.modulo.colaboradores.DTO;

import java.util.List;

public record OrganogramaResponse(
        List<DepartamentoInstitucional> departamentos,
        List<ColaboradorInstitucional> colaboradores
) {
    public record DepartamentoInstitucional(
            Long id,
            String nome,
            Long departamentoPaiId,
            Long gestorResponsavelId,
            String gestorResponsavel,
            Long estabelecimentoId,
            String estabelecimento,
            String empresa
    ) {
    }

    public record ColaboradorInstitucional(
            Long id,
            String nomeCompleto,
            Long cargoId,
            String cargo,
            Long departamentoId,
            String departamento,
            Long estabelecimentoId,
            String estabelecimento,
            String empresa,
            String centroCusto,
            String fotoVersao
    ) {
    }
}
