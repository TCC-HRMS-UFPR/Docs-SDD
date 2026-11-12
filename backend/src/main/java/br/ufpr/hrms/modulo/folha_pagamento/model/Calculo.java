package br.ufpr.hrms.modulo.folha_pagamento.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "calculo")
// PK e FK para variavel ao mesmo tempo, como no diagrama.
@PrimaryKeyJoinColumn(name = "id_variavel")
public class Calculo extends Variavel {

    // Tipo deve ser CALCULO ou CALCULO_CONTRATUAL (validado no service).
    @Column(nullable = false, length = 2000)
    private String expressao;
}
