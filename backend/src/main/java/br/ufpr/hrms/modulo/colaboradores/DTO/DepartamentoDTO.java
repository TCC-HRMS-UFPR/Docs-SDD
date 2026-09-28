package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DepartamentoDTO(
    Long id,
    
    @NotBlank(message = "O nome do departamento é obrigatório")
    String nomeDepartamento,
    
    @NotBlank(message = "O centro de custo é obrigatório")
    String centroCusto,

    @NotNull(message = "O estabelecimento do departamento é obrigatório")
    Long estabelecimentoId,

    Long departamentoPaiId,

    Long gestorResponsavelId
) {}
