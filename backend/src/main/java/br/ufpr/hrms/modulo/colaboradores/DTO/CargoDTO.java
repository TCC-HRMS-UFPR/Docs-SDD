package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record CargoDTO(
    Long id,
    
    @NotBlank(message = "O título do cargo é obrigatório")
    String titulo,
    
    String cbo,
    
    @NotNull(message = "O piso salarial é obrigatório")
    @PositiveOrZero(message = "O piso salarial não pode ser negativo")
    BigDecimal pisoSalarial,
    
    @NotNull(message = "O teto salarial é obrigatório")
    @PositiveOrZero(message = "O teto salarial não pode ser negativo")
    BigDecimal tetoSalarial,
    
    Boolean ativo
) {}
