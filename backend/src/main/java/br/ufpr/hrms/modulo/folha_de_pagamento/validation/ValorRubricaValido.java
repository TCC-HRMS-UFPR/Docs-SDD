package br.ufpr.hrms.modulo.folha_de_pagamento.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ValorRubricaValidoValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValorRubricaValido {

    String message() default "Os metadados do tipo de valor da rubrica são inválidos";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
