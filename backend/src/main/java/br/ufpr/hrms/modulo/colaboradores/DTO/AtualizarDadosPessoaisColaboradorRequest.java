package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** CPF, data de nascimento e e-mail corporativo têm fluxos próprios e não são alterados por esta operação. */
public record AtualizarDadosPessoaisColaboradorRequest(
        @NotBlank @Size(max = 150) String nomeCompleto,
        @NotNull Sexo sexo,
        @NotNull EstadoCivil estadoCivil,
        @NotBlank @Pattern(regexp = "\\d{5}-?\\d{3}") String cep,
        @NotBlank @Size(max = 160) String logradouro,
        @NotBlank @Size(max = 20) String numero,
        @Size(max = 100) String complemento,
        @NotBlank @Size(max = 100) String bairro,
        @NotBlank @Size(max = 100) String cidade,
        @NotBlank @Pattern(regexp = "[A-Za-z]{2}") String uf
) {
}
