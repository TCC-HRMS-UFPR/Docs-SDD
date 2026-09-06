package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record EstabelecimentoDTO(
    Long id,
    
    @NotBlank(message = "O nome do estabelecimento é obrigatório")
    String nomeEstabelecimento,
    
    @NotBlank(message = "O CNPJ é obrigatório")
    @Pattern(regexp = "\\d{14}", message = "O CNPJ deve conter exatamente 14 dígitos numéricos")
    String cnpj,

    @NotNull(message = "A empresa do estabelecimento é obrigatória")
    Long empresaId
) {}
