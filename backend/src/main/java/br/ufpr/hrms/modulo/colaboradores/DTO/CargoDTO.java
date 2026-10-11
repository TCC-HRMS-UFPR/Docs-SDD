package br.ufpr.hrms.modulo.colaboradores.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

public record CargoDTO(
    Long id,
    
    @NotBlank(message = "O título do cargo é obrigatório")
    @Size(max = 255, message = "O título deve ter no máximo 255 caracteres")
    String titulo,
    
    @Size(max = 7, message = "O CBO deve ter no máximo sete caracteres")
    String cbo,
    
    @NotNull(message = "O piso salarial é obrigatório")
    @PositiveOrZero(message = "O piso salarial não pode ser negativo")
    @Digits(integer = 17, fraction = 2, message = "O valor deve ter no máximo 17 dígitos inteiros e 2 casas decimais")
    BigDecimal pisoSalarial,
    
    @NotNull(message = "O teto salarial é obrigatório")
    @PositiveOrZero(message = "O teto salarial não pode ser negativo")
    @Digits(integer = 17, fraction = 2, message = "O valor deve ter no máximo 17 dígitos inteiros e 2 casas decimais")
    BigDecimal tetoSalarial,
    
    Boolean ativo
) {}
