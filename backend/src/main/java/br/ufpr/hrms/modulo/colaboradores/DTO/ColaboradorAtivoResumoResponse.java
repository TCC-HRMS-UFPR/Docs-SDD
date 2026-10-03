package br.ufpr.hrms.modulo.colaboradores.DTO;

public record ColaboradorAtivoResumoResponse(
        Long id,
        String nomeCompleto,
        String cpfMascarado,
        String emailCorporativo,
        String matricula,
        String cargo,
        String departamento
) {
}
