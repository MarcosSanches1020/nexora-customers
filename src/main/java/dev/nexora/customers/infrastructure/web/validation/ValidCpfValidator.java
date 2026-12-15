package dev.nexora.customers.infrastructure.web.validation;

import dev.nexora.customers.domain.exception.InvalidCpfException;
import dev.nexora.customers.domain.model.Cpf;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidCpfValidator implements ConstraintValidator<ValidCpf, String> {

    @Override
    public boolean isValid(String digits, ConstraintValidatorContext context) {
        if (digits == null) {
            return true;
        }
        try {
            new Cpf(digits);
            return true;
        } catch (InvalidCpfException invalid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(invalid.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
