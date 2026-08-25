package br.ufpr.hrms.modulo.folha_de_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RubricaDTO(
    Long id,
    
    @NotBlank(message = "O código eSocial é obrigatório")
    String codigoESocial,
    
    @NotBlank(message = "A descrição é obrigatória")
    String descricao,
    
    @NotNull(message = "O tipo da rubrica é obrigatório")
    TipoRubrica tipo,
    
    @NotNull(message = "Informar a incidência de INSS é obrigatório")
    Boolean incideInss,
    
    @NotNull(message = "Informar a incidência de FGTS é obrigatório")
    Boolean incideFgts,
    
    @NotNull(message = "Informar a incidência de IRRF é obrigatório")
    Boolean incideIrrf,
    
    Boolean ativo
) {}