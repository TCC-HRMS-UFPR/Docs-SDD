package br.ufpr.hrms.modulo.admissao.DTO;

import br.ufpr.hrms.modulo.colaboradores.model.EstadoCivil;
import br.ufpr.hrms.modulo.colaboradores.model.Sexo;
import br.ufpr.hrms.modulo.colaboradores.model.StatusColaborador;
import java.time.LocalDate;
import java.util.List;

public record AdmissaoDetalheResponse(
        Long id,
        StatusColaborador status,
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
        String emailCorporativo,
        List<DependenteAdmissaoResponse> dependentes,
        ContratoAdmissaoResponse contrato
) {
}
