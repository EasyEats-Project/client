package com.easyeats.client.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CnpjValidator implements ConstraintValidator<Cnpj, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Obrigatoriedade é responsabilidade de @NotBlank; aqui só se valida o formato quando há valor.
        return value == null || CnpjUtils.isValid(value);
    }
}
