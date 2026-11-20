package br.ufpr.hrms.modulo.colaboradores.model;

import java.util.EnumSet;
import java.util.Set;

public enum StatusContrato {
    EM_ADMISSAO,
    ATIVO,
    AFASTADO,
    FERIAS,
    ENCERRADO,
    CANCELADO;

    // Situações que recebem folha. Férias e afastamento não mudam o cálculo (fora do escopo).
    public static final Set<StatusContrato> COM_FOLHA = EnumSet.of(ATIVO, FERIAS, AFASTADO);
}
