"""Gera backend/src/main/resources/db/demo/02-folha-pagamento.sql (dados de exemplo da folha).

As folhas de AGOSTO a OUTUBRO são calculadas pelo próprio motor e congeladas no SQL. Para regerar, com o
backend e um PostgreSQL vazio (ex.: contêiner "pg"):
  1. python gerar_folha_demo.py etapa-a ../../src/main/resources/db/demo/02-folha-pagamento.sql
     (uploads CALCULANDO, sem folhas)
  2. Suba o backend com SPRING_PROFILES_ACTIVE=reset,demo apontando para esse banco e espere a retomada
     calcular os uploads (todos ficam CALCULADO, exceto o FALHO).
  3. python gerar_folha_demo.py congelar ../../src/main/resources/db/demo/02-folha-pagamento.sql pg hrms hrms
     (lê as folhas do banco via "docker exec <contêiner> psql" e grava a versão final)
"""
import json
import subprocess
import sys

ENTRADA_IDS = {"HORAS_EXTRAS_50": 4, "FALTAS_DIAS": 5, "HORAS_ADICIONAL_NOTURNO": 6, "HORAS_TRABALHADAS": 24,
               "DIAS_TRABALHADOS": 25, "DIAS_UTEIS": 26, "DIAS_REPOUSO": 27}

# competência id -> (ano, mes, status final)
COMPETENCIAS = {
    1: (2026, "AGOSTO", "PUBLICADA"),
    2: (2026, "SETEMBRO", "PUBLICADA"),
    3: (2026, "OUTUBRO", "FECHADA"),
    4: (2026, "NOVEMBRO", "ABERTA"),
}

# Dias úteis e de repouso (domingos e feriados nacionais) de cada competência, para o DSR.
# Feriados: 07/09 e 02/11 (Lei 662/1949), 12/10 (Lei 6.802/1980), 20/11 (Lei 14.759/2023); 15/11/2026 é domingo.
DIAS_DO_MES = {1: (26, 5), 2: (25, 5), 3: (26, 5), 4: (23, 7)}


def com_dias(competencia, por_contrato):
    uteis, repouso = DIAS_DO_MES[competencia]
    return {contrato: {**valores, "DIAS_UTEIS": uteis, "DIAS_REPOUSO": repouso}
            for contrato, valores in por_contrato.items()}


# upload id -> (competência, responsável, horário, status, contratos ausentes, mensagem de falha, entradas por contrato)
# Contrato 10 = aprendiz (admitido em 10/08: 22 dias em agosto); 11 = horista (horas trabalhadas no mês).
UPLOADS = {
    1: (1, 2, "2026-08-27 10:12:00-03", "CALCULADO", None, None, com_dias(1, {
        1: {"HORAS_EXTRAS_50": 0}, 2: {"HORAS_EXTRAS_50": 4}, 3: {"HORAS_EXTRAS_50": 10, "FALTAS_DIAS": 1},
        4: {"HORAS_EXTRAS_50": 0, "HORAS_ADICIONAL_NOTURNO": 12}, 5: {"HORAS_EXTRAS_50": 2},
        6: {"HORAS_EXTRAS_50": 0}, 7: {"HORAS_EXTRAS_50": 6}, 8: {"HORAS_EXTRAS_50": 0},
        10: {"HORAS_EXTRAS_50": 0, "DIAS_TRABALHADOS": 22},
        11: {"HORAS_EXTRAS_50": 4, "HORAS_TRABALHADAS": 190}})),
    2: (2, 2, "2026-09-28 09:40:00-03", "CALCULADO", None, None, com_dias(2, {
        1: {"HORAS_EXTRAS_50": 0}, 2: {"HORAS_EXTRAS_50": 0}, 3: {"HORAS_EXTRAS_50": 8},
        4: {"HORAS_EXTRAS_50": 0, "HORAS_ADICIONAL_NOTURNO": 8}, 5: {"HORAS_EXTRAS_50": 0, "FALTAS_DIAS": 2},
        6: {"HORAS_EXTRAS_50": 5}, 7: {"HORAS_EXTRAS_50": 3}, 8: {"HORAS_EXTRAS_50": 0},
        10: {"HORAS_EXTRAS_50": 0}, 11: {"HORAS_EXTRAS_50": 0, "HORAS_TRABALHADAS": 182}})),
    # Falhou: o contrato 4 veio sem a entrada obrigatória. Corrigido no upload 4.
    3: (3, 2, "2026-10-27 15:05:00-03", "FALHO", None,
        "A matrícula MAT-00000004 não tem as entradas obrigatórias: HORAS_EXTRAS_50.", com_dias(3, {
        1: {"HORAS_EXTRAS_50": 0}, 2: {"HORAS_EXTRAS_50": 6}, 3: {"HORAS_EXTRAS_50": 12},
        4: {"HORAS_ADICIONAL_NOTURNO": 10}, 5: {"HORAS_EXTRAS_50": 0},
        6: {"HORAS_EXTRAS_50": 0}, 7: {"HORAS_EXTRAS_50": 0}, 8: {"HORAS_EXTRAS_50": 0},
        10: {"HORAS_EXTRAS_50": 0}, 11: {"HORAS_EXTRAS_50": 2, "HORAS_TRABALHADAS": 188}})),
    4: (3, 1, "2026-10-28 11:20:00-03", "CALCULADO", None, None, com_dias(3, {
        1: {"HORAS_EXTRAS_50": 0}, 2: {"HORAS_EXTRAS_50": 6}, 3: {"HORAS_EXTRAS_50": 12},
        4: {"HORAS_EXTRAS_50": 0, "HORAS_ADICIONAL_NOTURNO": 10}, 5: {"HORAS_EXTRAS_50": 0},
        6: {"HORAS_EXTRAS_50": 0}, 7: {"HORAS_EXTRAS_50": 0}, 8: {"HORAS_EXTRAS_50": 0},
        10: {"HORAS_EXTRAS_50": 0}, 11: {"HORAS_EXTRAS_50": 2, "HORAS_TRABALHADAS": 188}})),
    # Calculado no início da aplicação (retomada de uploads CALCULANDO).
    5: (4, 2, "2026-11-19 16:30:00-03", "CALCULANDO", None, None, com_dias(4, {
        1: {"HORAS_EXTRAS_50": 0}, 2: {"HORAS_EXTRAS_50": 3}, 3: {"HORAS_EXTRAS_50": 6, "FALTAS_DIAS": 1},
        4: {"HORAS_EXTRAS_50": 0, "HORAS_ADICIONAL_NOTURNO": 6}, 5: {"HORAS_EXTRAS_50": 0},
        6: {"HORAS_EXTRAS_50": 2}, 7: {"HORAS_EXTRAS_50": 0}, 8: {"HORAS_EXTRAS_50": 0},
        10: {"HORAS_EXTRAS_50": 0}, 11: {"HORAS_EXTRAS_50": 3, "HORAS_TRABALHADAS": 168}})),
}
UPLOAD_SELECIONADO = {1: 1, 2: 2, 3: 4, 4: 5}

# Valores por contrato, na ordem de VARIAVEIS_CONTRATUAIS. Contrato 9 está em admissão e fica sem configuração.
# Estágio (8): sem FGTS. Aprendiz (10): FGTS de 2%. O horista (11) é quem tem HORAS_TRABALHADAS no upload.
VARIAVEIS_CONTRATUAIS = (2, 19, 21, 23)  # DEPENDENTES_IRRF, HORAS_MENSAIS, PERCENTUAL_INSALUBRIDADE, ALIQUOTA_FGTS
VALORES_CONTRATUAIS = {
    1: (0, 220, 0, 0.08), 2: (0, 220, 0.2, 0.08), 3: (1, 200, 0, 0.08),
    4: (0, 220, 0, 0.08), 5: (0, 220, 0, 0.08), 6: (2, 220, 0, 0.08),
    7: (0, 220, 0.2, 0.08), 8: (0, 150, 0, 0), 10: (0, 150, 0, 0.02),
    11: (0, 220, 0, 0.08),
}
# AUXILIO_EDUCACAO (3) só em dois contratos.
AUXILIO_EDUCACAO = {3: 350.00, 8: 200.00}

# Cálculos contratuais: vale-transporte (8) só para empregados; INSS (14) para todos menos o estagiário (8).
ASSOCIACOES = {8: (2, 3, 5, 7, 10, 11), 14: (1, 2, 3, 4, 5, 6, 7, 10, 11)}


def valores_contratuais():
    linhas, proximo = [], 1
    for contrato, valores in VALORES_CONTRATUAIS.items():
        itens = []
        for variavel, valor in zip(VARIAVEIS_CONTRATUAIS, valores):
            itens.append(f"({proximo}, {contrato}, {variavel}, {valor}, NULL)")
            proximo += 1
        linhas.append("    " + ", ".join(itens))
    linhas.append("    " + ", ".join(f"({proximo + i}, {contrato}, 3, {valor:.2f}, NULL)"
                                     for i, (contrato, valor) in enumerate(AUXILIO_EDUCACAO.items())))
    return ",\n".join(linhas)


def associacoes():
    itens, proximo = [], 1
    for calculo, contratos in ASSOCIACOES.items():
        for contrato in contratos:
            itens.append(f"({proximo}, {contrato}, {calculo}, NULL)")
            proximo += 1
    return ",\n    ".join(", ".join(itens[i:i + 6]) for i in range(0, len(itens), 6))


CABECALHO = """-- Dados de exemplo (perfil "demo"): configuração da folha, competências, uploads e folhas calculadas.
-- Gerado por backend/scripts/demo/gerar_folha_demo.py: as folhas de AGOSTO a OUTUBRO foram calculadas pelo próprio
-- motor e congeladas aqui. Se mudar variáveis, expressões ou entradas, gere de novo em vez de editar à mão.
--
-- Estado na subida:
--   2026-08 e 2026-09 PUBLICADAS (aparecem em /api/eu/minhas-folhas)
--   2026-10 FECHADA, com um upload FALHO e o corrigido selecionado (pronta para publicar)
--   2026-11 com upload CALCULANDO: a retomada automática calcula na subida e a competência fica CALCULADA
-- Regras e valores legais de 2026; as fontes estão junto das tabelas, mais abaixo.

INSERT INTO fluxo_calculo (nome, flag_habilitado) VALUES ('FOLHA_PAGAMENTO', true);

-- Variáveis. REMUNERACAO é reservada: o valor vem de contratos_trabalho.remuneracao_atual.
-- Toda CONTRATUAL usada numa soma tem valor em todos os contratos: sem valor, o motor pula o nó e os dependentes.
INSERT INTO variavel (id, fluxo_calculo, nome, tipo, tipo_rubrica, flag_obrigatoria, hora_exclusao) VALUES
    (1, 'FOLHA_PAGAMENTO', 'REMUNERACAO', 'CONTRATUAL', NULL, false, NULL),
    (2, 'FOLHA_PAGAMENTO', 'DEPENDENTES_IRRF', 'CONTRATUAL', NULL, false, NULL),
    (3, 'FOLHA_PAGAMENTO', 'AUXILIO_EDUCACAO', 'CONTRATUAL', 'PROVENTO', false, NULL),
    (4, 'FOLHA_PAGAMENTO', 'HORAS_EXTRAS_50', 'ENTRADA', NULL, true, NULL),
    (5, 'FOLHA_PAGAMENTO', 'FALTAS_DIAS', 'ENTRADA', NULL, false, NULL),
    (6, 'FOLHA_PAGAMENTO', 'HORAS_ADICIONAL_NOTURNO', 'ENTRADA', NULL, false, NULL),
    (7, 'FOLHA_PAGAMENTO', 'INSALUBRIDADE', 'CALCULO', 'PROVENTO', false, NULL),
    (8, 'FOLHA_PAGAMENTO', 'VALE_TRANSPORTE', 'CALCULO_CONTRATUAL', 'DESCONTO', false, NULL),
    (9, 'FOLHA_PAGAMENTO', 'SALARIO_HORA', 'CALCULO', NULL, false, NULL),
    (11, 'FOLHA_PAGAMENTO', 'VALOR_HORAS_EXTRAS', 'CALCULO', 'PROVENTO', false, NULL),
    (12, 'FOLHA_PAGAMENTO', 'VALOR_ADICIONAL_NOTURNO', 'CALCULO', 'PROVENTO', false, NULL),
    (13, 'FOLHA_PAGAMENTO', 'BASE_INSS', 'CALCULO', NULL, false, NULL),
    (14, 'FOLHA_PAGAMENTO', 'INSS', 'CALCULO_CONTRATUAL', 'DESCONTO', false, NULL),
    (15, 'FOLHA_PAGAMENTO', 'BASE_IRRF', 'CALCULO', NULL, false, NULL),
    (16, 'FOLHA_PAGAMENTO', 'IRRF', 'CALCULO', 'DESCONTO', false, NULL),
    (17, 'FOLHA_PAGAMENTO', 'FGTS', 'CALCULO', 'INFORMATIVO', false, NULL),
    -- Excluída logicamente: mostra que a exclusão preserva a linha.
    (18, 'FOLHA_PAGAMENTO', 'BONUS_ANTIGO', 'ENTRADA', 'PROVENTO', false, '2026-07-15 09:00:00-03'),
    (19, 'FOLHA_PAGAMENTO', 'HORAS_MENSAIS', 'CONTRATUAL', NULL, false, NULL),
    (21, 'FOLHA_PAGAMENTO', 'PERCENTUAL_INSALUBRIDADE', 'CONTRATUAL', NULL, false, NULL),
    (23, 'FOLHA_PAGAMENTO', 'ALIQUOTA_FGTS', 'CONTRATUAL', NULL, false, NULL),
    (24, 'FOLHA_PAGAMENTO', 'HORAS_TRABALHADAS', 'ENTRADA', NULL, false, NULL),
    (25, 'FOLHA_PAGAMENTO', 'DIAS_TRABALHADOS', 'ENTRADA', NULL, false, NULL),
    (26, 'FOLHA_PAGAMENTO', 'DIAS_UTEIS', 'ENTRADA', NULL, false, NULL),
    (27, 'FOLHA_PAGAMENTO', 'DIAS_REPOUSO', 'ENTRADA', NULL, false, NULL),
    (28, 'FOLHA_PAGAMENTO', 'SALARIO_MINIMO', 'CALCULO', NULL, false, NULL),
    (29, 'FOLHA_PAGAMENTO', 'SALARIO_MENSALISTA', 'CALCULO', 'PROVENTO', false, NULL),
    (30, 'FOLHA_PAGAMENTO', 'SALARIO_HORISTA', 'CALCULO', 'PROVENTO', false, NULL),
    (31, 'FOLHA_PAGAMENTO', 'DSR', 'CALCULO', 'PROVENTO', false, NULL),
    (32, 'FOLHA_PAGAMENTO', 'IRRF_TABELA', 'CALCULO', NULL, false, NULL),
    (33, 'FOLHA_PAGAMENTO', 'REDUCAO_IRRF', 'CALCULO', NULL, false, NULL);

-- Tabelas de 2026: INSS (Portaria Interministerial MPS/MF 13/2026), IRRF (tabela progressiva e redução da
-- Lei 15.270/2025, Receita Federal), salário mínimo (Decreto 12.797/2025).
INSERT INTO calculo (id_variavel, expressao) VALUES
    (28, '1621.00'),
    (9, '#HORAS_MENSAIS > 0 ? #REMUNERACAO / #HORAS_MENSAIS : 0'),
    (29, '#HORAS_TRABALHADAS > 0 ? 0 : (#DIAS_TRABALHADOS > 0 ? #REMUNERACAO * #DIAS_TRABALHADOS / 30 : #REMUNERACAO) - #REMUNERACAO * #FALTAS_DIAS / 30'),
    (30, '#SALARIO_HORA * #HORAS_TRABALHADAS'),
    (11, '#SALARIO_HORA * 1.5 * #HORAS_EXTRAS_50'),
    (12, '#SALARIO_HORA * 0.2 * #HORAS_ADICIONAL_NOTURNO'),
    (31, '#DIAS_UTEIS > 0 ? (#SALARIO_HORISTA + #VALOR_HORAS_EXTRAS + #VALOR_ADICIONAL_NOTURNO) * #DIAS_REPOUSO / #DIAS_UTEIS : 0'),
    (7, '#SALARIO_MINIMO * #PERCENTUAL_INSALUBRIDADE'),
    (8, '(#SALARIO_MENSALISTA + #SALARIO_HORISTA) * 0.06'),
    (13, '#SALARIO_MENSALISTA + #SALARIO_HORISTA + #DSR + #VALOR_HORAS_EXTRAS + #VALOR_ADICIONAL_NOTURNO + #INSALUBRIDADE'),
    (14, '#BASE_INSS <= 1621.00 ? #BASE_INSS * 0.075 : (#BASE_INSS <= 2902.84 ? #BASE_INSS * 0.09 - 24.315 : (#BASE_INSS <= 4354.27 ? #BASE_INSS * 0.12 - 111.4002 : (#BASE_INSS <= 8475.55 ? #BASE_INSS * 0.14 - 198.4856 : 988.0914)))'),
    (15, '#BASE_INSS - (#INSS + #DEPENDENTES_IRRF * 189.59 > 607.20 ? #INSS + #DEPENDENTES_IRRF * 189.59 : 607.20)'),
    (32, '#BASE_IRRF <= 2428.80 ? 0 : (#BASE_IRRF <= 2826.65 ? #BASE_IRRF * 0.075 - 182.16 : (#BASE_IRRF <= 3751.05 ? #BASE_IRRF * 0.15 - 394.16 : (#BASE_IRRF <= 4664.68 ? #BASE_IRRF * 0.225 - 675.49 : #BASE_IRRF * 0.275 - 908.73)))'),
    (33, '#BASE_INSS <= 5000 ? #IRRF_TABELA : (#BASE_INSS <= 7350 ? (978.62 - 0.133145 * #BASE_INSS < #IRRF_TABELA ? 978.62 - 0.133145 * #BASE_INSS : #IRRF_TABELA) : 0)'),
    (16, '#IRRF_TABELA - #REDUCAO_IRRF'),
    (17, '#BASE_INSS * #ALIQUOTA_FGTS');

-- Configuração por contrato: DEPENDENTES_IRRF, HORAS_MENSAIS, PERCENTUAL_INSALUBRIDADE e ALIQUOTA_FGTS em todos os
-- contratos; AUXILIO_EDUCACAO só em dois.
INSERT INTO entrada_contratual (id, id_contrato, id_variavel, valor, hora_exclusao) VALUES
""" + valores_contratuais() + """;

-- Vale-transporte só para empregados; INSS para todos menos o estagiário (sem INSS, o IRRF dele não é calculado).
INSERT INTO associacao_calculo_contratual (id, id_contrato, id_calculo, hora_exclusao) VALUES
    """ + associacoes() + """;
"""


def sql_texto(valor):
    return "NULL" if valor is None else "'" + valor.replace("'", "''") + "'"


def gerar(calculado):
    partes = [CABECALHO]
    partes.append("INSERT INTO competencia (id, ano, mes, tipo) VALUES\n    " + ",\n    ".join(
        f"({cid}, {ano}, '{mes}', 'ORDINARIA')" for cid, (ano, mes, _) in COMPETENCIAS.items()) + ";\n")

    # Status e upload se referenciam: status entra sem upload e é atualizado depois.
    linhas = []
    for cid, (_, _, final) in COMPETENCIAS.items():
        if calculado and final != "ABERTA":
            tot = calculado["totais"][str(UPLOAD_SELECIONADO[cid])]
            linhas.append(f"({cid}, {cid}, 'FOLHA_PAGAMENTO', '{final}', {tot['bruto']}, {tot['contratos']})")
        else:
            linhas.append(f"({cid}, {cid}, 'FOLHA_PAGAMENTO', 'ABERTA', NULL, NULL)")
    partes.append("INSERT INTO status_competencia_fluxo_calculo (id, id_competencia, nome_fluxo_calculo, status,\n"
                  "                                              total_bruto_calculado, total_contratos_calculados) VALUES\n    "
                  + ",\n    ".join(linhas) + ";\n")

    linhas = []
    for uid, (cid, resp, horario, status, ausentes, falha, _) in UPLOADS.items():
        if not calculado and status == "CALCULADO":
            status = "CALCULANDO"
        linhas.append(f"({uid}, {cid}, {resp}, '{horario}', '{status}', {sql_texto(ausentes)}, {sql_texto(falha)})")
    partes.append("INSERT INTO upload (id, id_status_competencia_fluxo_calculo, id_colaborador_responsavel, horario, status,\n"
                  "                    contratos_ausentes, mensagem_falha) VALUES\n    " + ",\n    ".join(linhas) + ";\n")
    for cid, uid in UPLOAD_SELECIONADO.items():
        partes.append(f"UPDATE status_competencia_fluxo_calculo SET id_upload_utilizado = {uid} WHERE id = {cid};\n")

    ec_linhas, en_linhas = [], []
    ec_id = en_id = 0
    for uid, (*_, entradas) in UPLOADS.items():
        for contrato, valores in entradas.items():
            ec_id += 1
            ec_linhas.append(f"({ec_id}, {uid}, {contrato})")
            for nome, valor in valores.items():
                en_id += 1
                en_linhas.append(f"({en_id}, {ec_id}, {ENTRADA_IDS[nome]}, {valor})")
    partes.append("\nINSERT INTO entrada_colaborador (id, id_upload, id_contrato) VALUES\n    "
                  + ",\n    ".join(ec_linhas) + ";\n")
    partes.append("INSERT INTO entrada (id, id_entrada_colaborador, id_variavel, valor) VALUES\n    "
                  + ",\n    ".join(en_linhas) + ";\n")

    tabelas = ["variavel", "entrada_contratual", "associacao_calculo_contratual", "competencia",
               "status_competencia_fluxo_calculo", "upload", "entrada_colaborador", "entrada"]
    if calculado:
        partes.append("\n-- Folhas calculadas pelo motor (não editar à mão).\n")
        partes.append("INSERT INTO folha_pagamento (id, id_entrada_colaborador, total_proventos, total_descontos, salario_liquido) VALUES\n    "
                      + ",\n    ".join(calculado["folhas"]) + ";\n")
        partes.append("INSERT INTO valor_calculado (id, id_folha_pagamento, id_variavel, valor, id_entrada_contratual) VALUES\n    "
                      + ",\n    ".join(calculado["valores"]) + ";\n")
        tabelas += ["folha_pagamento", "valor_calculado"]

    partes.append("\n-- Identidades continuam a partir do maior id inserido.\n")
    for tabela in tabelas:
        partes.append(f"SELECT setval(pg_get_serial_sequence('{tabela}', 'id'), (SELECT max(id) FROM {tabela}));\n")
    return "".join(partes)


def consultar(conteiner, banco, usuario, sql):
    saida = subprocess.run(["docker", "exec", conteiner, "psql", "-U", usuario, "-d", banco, "-At", "-F|", "-c", sql],
                           check=True, capture_output=True, text=True).stdout
    return [linha.split("|") for linha in saida.split()]


def congelar(conteiner, banco, usuario):
    uploads = ",".join(str(UPLOAD_SELECIONADO[cid]) for cid, (_, _, final) in COMPETENCIAS.items() if final != "ABERTA")
    folhas = consultar(conteiner, banco, usuario,
                       "select f.id, f.id_entrada_colaborador, f.total_proventos, f.total_descontos, f.salario_liquido "
                       "from folha_pagamento f join entrada_colaborador ec on ec.id = f.id_entrada_colaborador "
                       f"where ec.id_upload in ({uploads}) order by ec.id")
    novo = {}
    calculado = {"folhas": [], "valores": [], "totais": {}}
    for indice, (fid, ec, proventos, descontos, liquido) in enumerate(folhas, 1):
        novo[fid] = indice
        calculado["folhas"].append(f"({indice}, {ec}, {proventos}, {descontos}, {liquido})")
    valores = consultar(conteiner, banco, usuario,
                        "select id_folha_pagamento, id_variavel, valor, coalesce(id_entrada_contratual::text, 'NULL') "
                        "from valor_calculado order by id_folha_pagamento, id_variavel")
    # Ordena pela folha renumerada: a ordem do banco depende de qual thread terminou primeiro.
    selecionados = sorted((novo[fid], int(variavel), valor, entrada)
                          for fid, variavel, valor, entrada in valores if fid in novo)
    for vid, (folha, variavel, valor, entrada) in enumerate(selecionados, 1):
        calculado["valores"].append(f"({vid}, {folha}, {variavel}, {valor}, {entrada})")
    for upload, bruto, contratos in consultar(conteiner, banco, usuario,
            "select id_upload_utilizado, total_bruto_calculado, total_contratos_calculados "
            "from status_competencia_fluxo_calculo where id_upload_utilizado is not null"):
        calculado["totais"][upload] = {"bruto": bruto, "contratos": contratos}
    return calculado


if __name__ == "__main__":
    modo, destino = sys.argv[1], sys.argv[2]
    calculado = congelar(*sys.argv[3:6]) if modo == "congelar" else None
    with open(destino, "w", encoding="utf-8", newline="\n") as saida:
        saida.write(gerar(calculado))
    print("ok", destino, modo)
