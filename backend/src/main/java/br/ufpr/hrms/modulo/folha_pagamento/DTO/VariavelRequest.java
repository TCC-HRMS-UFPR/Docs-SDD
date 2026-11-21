package br.ufpr.hrms.modulo.folha_pagamento.DTO;

import br.ufpr.hrms.modulo.folha_pagamento.model.TipoRubrica;
import br.ufpr.hrms.modulo.folha_pagamento.model.TipoVariavel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Cria/atualiza uma variável; expressao só para CALCULO e CALCULO_CONTRATUAL (validado no service).
public record VariavelRequest(
        @NotBlank(message = "O nome da variável é obrigatório")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres")
        String nome,

        @NotNull(message = "O tipo da variável é obrigatório")
        TipoVariavel tipo,

        // Null = não é rubrica.
        TipoRubrica tipoRubrica,

        // Só ENTRADA pode ser obrigatória; null = false.
        Boolean flagObrigatoria,

        @Size(max = 2000, message = "A expressão deve ter no máximo 2000 caracteres")
        String expressao
) {}
