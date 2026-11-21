package br.ufpr.hrms.modulo.folha_pagamento.config;

import org.hibernate.boot.ResourceStreamLocator;
import org.hibernate.boot.model.relational.Namespace;
import org.hibernate.boot.model.relational.SimpleAuxiliaryDatabaseObject;
import org.hibernate.boot.spi.AdditionalMappingContributions;
import org.hibernate.boot.spi.AdditionalMappingContributor;
import org.hibernate.boot.spi.InFlightMetadataCollector;
import org.hibernate.boot.spi.MetadataBuildingContext;
import java.util.Set;

// Unicidade só entre linhas ativas (exclusão lógica): índices únicos parciais do PostgreSQL.
// Não dá para usar @UniqueConstraint (NULLs em hora_exclusao nunca colidem) nem @Index(options) (o Hibernate 7
// gera uma constraint inline e o "where" vira SQL inválido). Registrado em
// META-INF/services/org.hibernate.boot.spi.AdditionalMappingContributor; criado após as tabelas.
public class IndicesParciaisFolhaPagamento implements AdditionalMappingContributor {

    private static final String[][] INDICES = {
            {"uk_variavel_fluxo_calculo_nome_ativa", "variavel", "fluxo_calculo, nome"},
            {"uk_entrada_contratual_contrato_variavel_ativa", "entrada_contratual", "id_contrato, id_variavel"},
            {"uk_associacao_calculo_contratual_contrato_calculo_ativa", "associacao_calculo_contratual",
                    "id_contrato, id_calculo"},
    };

    @Override
    public String getContributorName() {
        return "folha-pagamento-indices-parciais";
    }

    @Override
    public void contribute(
            AdditionalMappingContributions contributions,
            InFlightMetadataCollector metadata,
            ResourceStreamLocator resourceStreamLocator,
            MetadataBuildingContext buildingContext
    ) {
        Namespace namespace = metadata.getDatabase().getDefaultNamespace();
        for (String[] indice : INDICES) {
            String criar = "create unique index " + indice[0] + " on " + indice[1]
                    + " (" + indice[2] + ") where hora_exclusao is null";
            String remover = "drop index if exists " + indice[0];
            contributions.contributeAuxiliaryDatabaseObject(
                    new SimpleAuxiliaryDatabaseObject(namespace, criar, remover, Set.of(), false));
        }
    }
}
