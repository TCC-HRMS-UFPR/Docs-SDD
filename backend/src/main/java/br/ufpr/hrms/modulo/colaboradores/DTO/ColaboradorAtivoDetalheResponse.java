package br.ufpr.hrms.modulo.colaboradores.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import java.time.LocalDate;

public record ColaboradorAtivoDetalheResponse(
        Long id,
        String nomeCompleto,
        String cpf,
        LocalDate dataNascimento,
        Sexo sexo,
        EstadoCivil estadoCivil,
        String rg,
        String emailPessoal,
        String telefone,
        String cep,
        String logradouro,
        String numero,
        String complemento,
        String bairro,
        String cidade,
        String uf,
        ContratoAtivoResponse contrato,
        String fotoVersao
) {
    public ColaboradorAtivoDetalheResponse(
            Long id,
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
            String uf,
            ContratoAtivoResponse contrato
    ) {
        this(
                id,
                nomeCompleto,
                cpf,
                dataNascimento,
                sexo,
                estadoCivil,
                null,
                null,
                null,
                cep,
                logradouro,
                numero,
                complemento,
                bairro,
                cidade,
                uf,
                contrato,
                null
        );
    }
}
