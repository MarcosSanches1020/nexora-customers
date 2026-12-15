package dev.nexora.customers.domain.model;

import java.time.LocalDate;
import java.util.Objects;

import dev.nexora.customers.domain.exception.InvalidCustomerDataException;

public record PersonalData(
        String fullName,
        LocalDate birthDate,
        String phone,
        Money monthlyIncome,
        Address residentialAddress) {

    public PersonalData {
        fullName = requireNotBlank(fullName);
        Objects.requireNonNull(birthDate, "birthDate");
        Objects.requireNonNull(phone, "phone");
        Objects.requireNonNull(monthlyIncome, "monthlyIncome");
        Objects.requireNonNull(residentialAddress, "residentialAddress");
        if (monthlyIncome.amountCents() < 0) {
            throw new InvalidCustomerDataException("renda mensal nao pode ser negativa");
        }
    }

    private static String requireNotBlank(String fullName) {
        String stripped = fullName == null ? "" : UnicodeText.stripSpaces(fullName);
        if (stripped.isEmpty()) {
            throw new InvalidCustomerDataException("nome completo e obrigatorio");
        }
        return stripped;
    }
}
