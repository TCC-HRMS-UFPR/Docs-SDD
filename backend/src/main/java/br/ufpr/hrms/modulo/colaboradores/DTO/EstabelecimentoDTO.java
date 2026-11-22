package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.validation.CnpjValido;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EstabelecimentoDTO(
    Long id,
    
    @NotBlank(message = "O nome do estabelecimento é obrigatório")
    String nomeEstabelecimento,
    
    @NotBlank(message = "O CNPJ é obrigatório")
    @CnpjValido
    String cnpj,

    @NotNull(message = "A empresa do estabelecimento é obrigatória")
    Long empresaId
) {}
