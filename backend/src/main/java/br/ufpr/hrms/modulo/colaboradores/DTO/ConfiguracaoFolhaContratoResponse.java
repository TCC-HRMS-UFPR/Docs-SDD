package br.ufpr.hrms.modulo.colaboradores.DTO;

import java.util.List;

// Configuração ativa da folha para um contrato.
public record ConfiguracaoFolhaContratoResponse(
        String matricula,
        List<EntradaContratualResponse> entradasContratuais,
        List<AssociacaoCalculoContratualResponse> associacoesCalculo
) {}
