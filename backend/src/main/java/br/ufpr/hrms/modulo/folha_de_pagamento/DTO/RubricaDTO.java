package br.ufpr.hrms.modulo.folha_de_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.model.TipoValorRubrica;
import br.ufpr.hrms.modulo.folha_de_pagamento.validation.ValorRubricaValido;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;

@ValorRubricaValido
public record RubricaDTO(
    Long id,
    
    @Size(max = 30, message = "O código eSocial deve ter no máximo 30 caracteres")
    String codigoESocial,
    
    @NotBlank(message = "A descrição é obrigatória")
    String descricao,
    
    @NotNull(message = "O tipo da rubrica é obrigatório")
    TipoRubrica tipo,

    @NotNull(message = "O tipo de valor da rubrica é obrigatório")
    TipoValorRubrica tipoValor,

    @DecimalMin(value = "0.0", inclusive = true, message = "O valor fixo não pode ser negativo")
    @Digits(integer = 17, fraction = 2, message = "O valor fixo deve ter no máximo 17 dígitos inteiros e duas casas decimais")
    BigDecimal valorFixo,

    @DecimalMin(value = "0.0", inclusive = false, message = "O percentual deve ser maior que zero")
    @Digits(integer = 3, fraction = 4, message = "O percentual deve ter no máximo três dígitos inteiros e quatro casas decimais")
    BigDecimal percentualSobreSalarioBase,

    @Size(max = 2000, message = "A fórmula customizada deve ter no máximo 2000 caracteres")
    String formulaCustomizada,
    
    @NotNull(message = "Informar a incidência de INSS é obrigatório")
    Boolean incideInss,
    
    @NotNull(message = "Informar a incidência de FGTS é obrigatório")
    Boolean incideFgts,
    
    @NotNull(message = "Informar a incidência de IRRF é obrigatório")
    Boolean incideIrrf,
    
    Boolean ativo
) {}
