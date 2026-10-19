package br.ufpr.hrms.modulo.colaboradores.DTO;

public record ColaboradorAtivoResumoResponse(
        Long id,
        String nomeCompleto,
        String cpfMascarado,
        String emailPessoal,
        String matricula,
        String cargo,
        String departamento,
        String fotoVersao
) {
}
