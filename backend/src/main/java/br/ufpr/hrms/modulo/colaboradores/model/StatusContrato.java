package br.ufpr.hrms.modulo.colaboradores.model;

import java.util.EnumSet;
import java.util.Set;

public enum StatusContrato {
    EM_ADMISSAO,
    ATIVO,
    AFASTADO,
    ENCERRADO,
    CANCELADO;

    // Situações que recebem folha. AFASTADO é só informativo e não muda o cálculo (limitação registrada).
    public static final Set<StatusContrato> COM_FOLHA = EnumSet.of(ATIVO, AFASTADO);
}
