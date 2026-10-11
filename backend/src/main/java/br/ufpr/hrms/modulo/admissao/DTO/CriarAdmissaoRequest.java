package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.admissao.validation.DocumentoNormalizador;
import br.ufpr.hrms.modulo.admissao.validation.CpfValido;
import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CriarAdmissaoRequest(
        @NotBlank(message = "O nome completo é obrigatório")
        @Size(max = 150, message = "O nome completo deve ter no máximo 150 caracteres")
        String nomeCompleto,

        @NotBlank(message = "O CPF é obrigatório")
        @CpfValido
        String cpf,

        @NotNull(message = "A data de nascimento é obrigatória")
        @Past(message = "A data de nascimento deve estar no passado")
        LocalDate dataNascimento,

        @NotNull(message = "O sexo é obrigatório")
        Sexo sexo,

        @NotNull(message = "O estado civil é obrigatório")
        EstadoCivil estadoCivil,

        @NotBlank(message = "O CEP é obrigatório")
        @Pattern(regexp = "\\d{5}-?\\d{3}", message = "O CEP deve conter oito dígitos")
        String cep,

        @NotBlank(message = "O logradouro é obrigatório")
        @Size(max = 160, message = "O logradouro deve ter no máximo 160 caracteres")
        String logradouro,

        @NotBlank(message = "O número é obrigatório")
        @Size(max = 20, message = "O número deve ter no máximo 20 caracteres")
        String numero,

        @Size(max = 100, message = "O complemento deve ter no máximo 100 caracteres")
        String complemento,

        @NotBlank(message = "O bairro é obrigatório")
        @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres")
        String bairro,

        @NotBlank(message = "A cidade é obrigatória")
        @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres")
        String cidade,

        @NotBlank(message = "A UF é obrigatória")
        @Pattern(regexp = DocumentoNormalizador.UF_PATTERN, message = "Informe uma UF brasileira válida")
        String uf,

        @Size(max = 20, message = "O RG deve ter no máximo 20 caracteres")
        String rg,

        @NotBlank(message = "O e-mail pessoal é obrigatório")
        @jakarta.validation.constraints.Email(message = "Informe um e-mail pessoal válido")
        @Size(max = 254, message = "O e-mail pessoal deve ter no máximo 254 caracteres")
        String emailPessoal,

        @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
        @Pattern(regexp = "(?:" + DocumentoNormalizador.TELEFONE_PATTERN + ")?", message = "Informe um telefone com DDD e 10 ou 11 dígitos; o prefixo +55 é opcional")
        String telefone
) {
    public CriarAdmissaoRequest(
            String nomeCompleto,
            String cpf,
            LocalDate dataNascimento,
            Sexo sexo,
            EstadoCivil estadoCivil,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf
    ) {
        this(nomeCompleto, cpf, dataNascimento, sexo, estadoCivil, cep, logradouro, numero, complemento, bairro, cidade, uf,
                null, "", null);
    }
}
