-- Dados de exemplo (perfil "demo"): estrutura organizacional, colaboradores e contratos.
-- Roda depois de o Hibernate criar o esquema (spring.jpa.defer-datasource-initialization).
-- Ids explícitos: os usuários do LDAP (colaborador-{id}) dependem deles. Ao mudar o modelo, ajuste aqui.
--
-- Usuários de login (senha = LDAP_SEED_PASSWORD), definidos em infra/openldap/seed/dit.ldif.template:
--   colaborador-1 Helena  GESTOR_RH       colaborador-5 Juliana FUNCIONARIO
--   colaborador-2 Rafael  FUNCIONARIO_RH  colaborador-6 Lucas   GESTOR
--   colaborador-3 Camila  FUNCIONARIO     colaborador-7 Mariana FUNCIONARIO (contrato AFASTADO)
--   colaborador-4 Bruno   GESTOR          colaborador-8 Pedro   FUNCIONARIO (estágio)
--   Sofia (id 9) está com a admissão em andamento: ainda não tem usuário.
--   Gabriel (id 10, aprendiz) e Renata (id 11, horista) existem para a folha e não têm usuário.

INSERT INTO empresas (id, razao_social, cnpj_principal, enquadramento_tributario, aliquota_rat, fator_fap) VALUES
    (1, 'Asgard Cloud Tecnologia Ltda.', '11222333000181', 'LUCRO_PRESUMIDO', 2.0000, 1.0000);

INSERT INTO estabelecimentos (id, nome_estabelecimento, cnpj, empresa_id) VALUES
    (1, 'Matriz Curitiba', '11222333000181', 1),
    (2, 'Filial São Paulo', '11222333000262', 1);

INSERT INTO cargos (id, titulo, cbo, piso_salarial, teto_salarial, ativo) VALUES
    (1, 'Diretor(a) de Recursos Humanos', '1232-05', 12000.00, 25000.00, true),
    (2, 'Analista de Recursos Humanos', '2524-05', 3500.00, 7000.00, true),
    (3, 'Gerente de Tecnologia da Informação', '1425-05', 10000.00, 20000.00, true),
    (4, 'Desenvolvedor(a) de Software', '2124-05', 4000.00, 12000.00, true),
    (5, 'Vendedor(a) Interno(a)', '5211-10', 2000.00, 4500.00, true),
    (6, 'Estagiário(a) de Tecnologia', NULL, 1200.00, 2000.00, true),
    (7, 'Assistente Administrativo(a)', '4110-10', 2200.00, 3500.00, true),
    (8, 'Gerente Comercial', '1423-05', 8000.00, 16000.00, true),
    (9, 'Aprendiz Administrativo(a)', '4110-05', 1000.00, 1600.00, true);

INSERT INTO jornadas_trabalho (id, descricao, horas_semanais, horas_mensais, ativo) VALUES
    (1, '44 horas semanais', 44, 220, true),
    (2, '40 horas semanais', 40, 200, true),
    (3, 'Estágio - 30 horas semanais', 30, 150, true),
    (4, 'Aprendizagem - 30 horas semanais', 30, 150, true);

INSERT INTO colaboradores (id, nome_completo, cpf, data_nascimento, sexo, estado_civil, rg, email_pessoal, telefone,
                           cep, logradouro, numero, complemento, bairro, cidade, uf, status) VALUES
    (1, 'Helena Duarte Martins', '12345678909', '1982-04-12', 'FEMININO', 'CASADO', '123456789', 'helena.duarte@exemplo.com', '41991110001',
     '80010000', 'Rua XV de Novembro', '100', 'Ap. 51', 'Centro', 'Curitiba', 'PR', 'ATIVO'),
    (2, 'Rafael Moreira Santos', '23456789173', '1991-09-03', 'MASCULINO', 'SOLTEIRO', '234567891', 'rafael.moreira@exemplo.com', '41991110002',
     '80420000', 'Avenida Sete de Setembro', '2500', NULL, 'Batel', 'Curitiba', 'PR', 'ATIVO'),
    (3, 'Camila Souza Oliveira', '34567891228', '1994-01-25', 'FEMININO', 'CASADO', '345678912', 'camila.souza@exemplo.com', '41991110003',
     '80240000', 'Rua Brigadeiro Franco', '730', 'Casa 2', 'Rebouças', 'Curitiba', 'PR', 'ATIVO'),
    (4, 'Bruno Almeida Rocha', '45678912364', '1986-07-30', 'MASCULINO', 'CASADO', '456789123', 'bruno.almeida@exemplo.com', '41991110004',
     '80530000', 'Rua Mateus Leme', '1500', NULL, 'Centro Cívico', 'Curitiba', 'PR', 'ATIVO'),
    (5, 'Juliana Pereira Lima', '56789123482', '1990-11-18', 'FEMININO', 'DIVORCIADO', '567891234', 'juliana.pereira@exemplo.com', '41991110005',
     '81020000', 'Avenida República Argentina', '980', 'Bloco B', 'Água Verde', 'Curitiba', 'PR', 'ATIVO'),
    (6, 'Lucas Ferreira Gomes', '67891234582', '1984-02-08', 'MASCULINO', 'CASADO', '678912345', 'lucas.ferreira@exemplo.com', '11991110006',
     '01310100', 'Avenida Paulista', '1000', 'Conj. 12', 'Bela Vista', 'São Paulo', 'SP', 'ATIVO'),
    (7, 'Mariana Costa Ribeiro', '78912345664', '1997-05-21', 'FEMININO', 'SOLTEIRO', '789123456', 'mariana.costa@exemplo.com', '11991110007',
     '04538132', 'Avenida Brigadeiro Faria Lima', '3477', NULL, 'Itaim Bibi', 'São Paulo', 'SP', 'ATIVO'),
    (8, 'Pedro Lima Carvalho', '89123456728', '2004-08-14', 'MASCULINO', 'SOLTEIRO', '891234567', 'pedro.lima@exemplo.com', '41991110008',
     '80060000', 'Rua Marechal Deodoro', '450', NULL, 'Centro', 'Curitiba', 'PR', 'ATIVO'),
    (9, 'Sofia Ribeiro Nunes', '91234567873', '1999-12-02', 'FEMININO', 'SOLTEIRO', '912345678', 'sofia.ribeiro@exemplo.com', '41991110009',
     '80215000', 'Rua Imaculada Conceição', '1155', NULL, 'Prado Velho', 'Curitiba', 'PR', 'ADMISSAO_EM_ANDAMENTO'),
    (10, 'Gabriel Santos Moura', '10293847541', '2008-05-10', 'MASCULINO', 'SOLTEIRO', '102938475', 'gabriel.moura@exemplo.com', '41991110010',
     '80050000', 'Rua Amintas de Barros', '320', NULL, 'Centro', 'Curitiba', 'PR', 'ATIVO'),
    (11, 'Renata Alves Prado', '56473829164', '1992-10-27', 'FEMININO', 'CASADO', '564738291', 'renata.prado@exemplo.com', '11991110011',
     '01415000', 'Rua Haddock Lobo', '595', NULL, 'Cerqueira César', 'São Paulo', 'SP', 'ATIVO');

-- Departamentos depois dos colaboradores: o gestor responsável é um colaborador.
INSERT INTO departamentos (id, nome_departamento, centro_custo, estabelecimento_id, departamento_pai_id, gestor_responsavel_id) VALUES
    (1, 'Diretoria', 'DIR-001', 1, NULL, 1),
    (2, 'Recursos Humanos', 'RH-001', 1, 1, 1),
    (3, 'Tecnologia', 'TI-001', 1, 1, 4),
    (4, 'Administrativo', 'ADM-001', 1, 1, NULL),
    (5, 'Comercial', 'COM-001', 2, NULL, 6);

INSERT INTO dependentes (id, colaborador_id, nome_completo, cpf, data_nascimento, grau_parentesco, incide_irrf,
                         elegivel_salario_familia, status) VALUES
    (1, 3, 'Theo Souza Oliveira', '13579246828', '2018-03-10', 'FILHO_A', true, true, 'ATIVO'),
    (2, 6, 'Patrícia Gomes Ferreira', '24681357928', '1986-09-22', 'CONJUGE', true, false, 'ATIVO'),
    (3, 6, 'Laura Gomes Ferreira', '97531864282', '2015-06-01', 'FILHO_A', true, true, 'ATIVO');

-- Matrícula = MAT-%08d do id do contrato (mesmo formato da efetivação da admissão).
INSERT INTO contratos_trabalho (id, matricula, colaborador_id, cargo_id, departamento_id, jornada_trabalho_id, tipo_contrato,
                                data_admissao, data_termino_prevista, remuneracao_atual, clausula_assecuratoria, status) VALUES
    (1, 'MAT-00000001', 1, 1, 2, 1, 'CLT_PRAZO_INDETERMINADO', '2019-03-01', NULL, 15000.00, false, 'ATIVO'),
    (2, 'MAT-00000002', 2, 2, 2, 1, 'CLT_PRAZO_INDETERMINADO', '2022-06-01', NULL, 4800.00, false, 'ATIVO'),
    (3, 'MAT-00000003', 3, 4, 3, 2, 'CLT_PRAZO_INDETERMINADO', '2021-02-01', NULL, 8500.00, false, 'ATIVO'),
    (4, 'MAT-00000004', 4, 3, 3, 1, 'CLT_PRAZO_INDETERMINADO', '2020-08-03', NULL, 14000.00, false, 'ATIVO'),
    (5, 'MAT-00000005', 5, 2, 2, 1, 'CLT_PRAZO_INDETERMINADO', '2023-01-09', NULL, 4200.00, false, 'ATIVO'),
    (6, 'MAT-00000006', 6, 8, 5, 1, 'CLT_PRAZO_INDETERMINADO', '2018-10-01', NULL, 9500.00, false, 'ATIVO'),
    (7, 'MAT-00000007', 7, 5, 5, 1, 'CLT_PRAZO_INDETERMINADO', '2024-04-01', NULL, 2600.00, false, 'AFASTADO'),
    (8, 'MAT-00000008', 8, 6, 3, 3, 'ESTAGIO', '2026-02-02', '2027-02-01', 1500.00, false, 'ATIVO'),
    -- Admissão em andamento: sem matrícula até a efetivação.
    (9, NULL, 9, 7, 4, 1, 'CLT_PRAZO_INDETERMINADO', '2026-12-01', NULL, 2400.00, false, 'EM_ADMISSAO'),
    -- Aprendiz (salário-mínimo-hora x 150 h) admitido no meio de agosto; horista com R$ 18,00 por hora (x 220 h).
    (10, 'MAT-00000010', 10, 9, 4, 4, 'JOVEM_APRENDIZ', '2026-08-10', '2028-08-09', 1105.50, false, 'ATIVO'),
    (11, 'MAT-00000011', 11, 5, 5, 1, 'CLT_PRAZO_INDETERMINADO', '2025-05-05', NULL, 3960.00, false, 'ATIVO');

-- Vigências contratuais: toda alteração exige uma vigência aberta (data_fim nula). Camila tem uma promoção.
INSERT INTO alteracoes_contratuais (id, contrato_id, data_inicio, data_fim, motivo, tipo_contrato, data_termino_prevista,
                                    remuneracao_atual, clausula_assecuratoria, cargo_id, departamento_id, jornada_trabalho_id) VALUES
    (1, 1, '2019-03-01', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 15000.00, false, 1, 2, 1),
    (2, 2, '2022-06-01', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 4800.00, false, 2, 2, 1),
    (3, 3, '2021-02-01', '2025-02-28', 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 6500.00, false, 4, 3, 2),
    (4, 3, '2025-03-01', NULL, 'PROMOCAO', 'CLT_PRAZO_INDETERMINADO', NULL, 8500.00, false, 4, 3, 2),
    (5, 4, '2020-08-03', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 14000.00, false, 3, 3, 1),
    (6, 5, '2023-01-09', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 4200.00, false, 2, 2, 1),
    (7, 6, '2018-10-01', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 9500.00, false, 8, 5, 1),
    (8, 7, '2024-04-01', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 2600.00, false, 5, 5, 1),
    (9, 8, '2026-02-02', NULL, 'ADMISSAO', 'ESTAGIO', '2027-02-01', 1500.00, false, 6, 3, 3),
    (10, 10, '2026-08-10', NULL, 'ADMISSAO', 'JOVEM_APRENDIZ', '2028-08-09', 1105.50, false, 9, 4, 4),
    (11, 11, '2025-05-05', NULL, 'ADMISSAO', 'CLT_PRAZO_INDETERMINADO', NULL, 3960.00, false, 5, 5, 1);

-- Identidades continuam a partir do maior id inserido.
SELECT setval(pg_get_serial_sequence('empresas', 'id'), (SELECT max(id) FROM empresas));
SELECT setval(pg_get_serial_sequence('estabelecimentos', 'id'), (SELECT max(id) FROM estabelecimentos));
SELECT setval(pg_get_serial_sequence('cargos', 'id'), (SELECT max(id) FROM cargos));
SELECT setval(pg_get_serial_sequence('jornadas_trabalho', 'id'), (SELECT max(id) FROM jornadas_trabalho));
SELECT setval(pg_get_serial_sequence('colaboradores', 'id'), (SELECT max(id) FROM colaboradores));
SELECT setval(pg_get_serial_sequence('departamentos', 'id'), (SELECT max(id) FROM departamentos));
SELECT setval(pg_get_serial_sequence('dependentes', 'id'), (SELECT max(id) FROM dependentes));
SELECT setval(pg_get_serial_sequence('contratos_trabalho', 'id'), (SELECT max(id) FROM contratos_trabalho));
SELECT setval(pg_get_serial_sequence('alteracoes_contratuais', 'id'), (SELECT max(id) FROM alteracoes_contratuais));
