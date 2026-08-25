package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;

public record DepartamentoDTO(
    Long id,
    
    @NotBlank(message = "O nome do departamento é obrigatório")
    String nomeDepartamento,
    
    @NotBlank(message = "O centro de custo é obrigatório")
    String centroCusto
) {}