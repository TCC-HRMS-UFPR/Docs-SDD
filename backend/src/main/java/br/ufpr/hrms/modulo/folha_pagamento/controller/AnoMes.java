package br.ufpr.hrms.modulo.folha_pagamento.controller;

import br.ufpr.hrms.modulo.folha_pagamento.model.Mes;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Competência no caminho da API: AAAA-MM (ex.: 2026-12). Formato inválido = 400.
record AnoMes(int ano, Mes mes) {

    private static final Pattern FORMATO = Pattern.compile("^(\\d{4})-(\\d{2})$");

    static AnoMes de(String texto) {
        Matcher partes = FORMATO.matcher(texto);
        if (partes.matches()) {
            int numeroMes = Integer.parseInt(partes.group(2));
            if (numeroMes >= 1 && numeroMes <= 12) {
                return new AnoMes(Integer.parseInt(partes.group(1)), Mes.doNumero(numeroMes));
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Competência inválida: use AAAA-MM (ex.: 2026-12).");
    }

    static String texto(int ano, Mes mes) {
        return "%04d-%02d".formatted(ano, mes.numero());
    }
}
