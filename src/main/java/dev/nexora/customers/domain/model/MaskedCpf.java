package dev.nexora.customers.domain.model;

import java.util.regex.Pattern;

public record MaskedCpf(String lastFive) {

    private static final Pattern FIVE_DIGITS = Pattern.compile("[0-9]{5}");
    private static final int VISIBLE_BASE_DIGITS = 3;
    private static final String HIDDEN_PREFIX = "***.***.";
    private static final String CHECK_DIGITS_SEPARATOR = "-";

    public MaskedCpf {
        if (lastFive == null || !FIVE_DIGITS.matcher(lastFive).matches()) {
            throw new IllegalArgumentException("a mascara do CPF precisa dos ultimos 5 digitos");
        }
    }

    public static MaskedCpf of(Cpf cpf) {
        return new MaskedCpf(cpf.lastFive());
    }

    public String value() {
        return HIDDEN_PREFIX + lastFive.substring(0, VISIBLE_BASE_DIGITS)
                + CHECK_DIGITS_SEPARATOR + lastFive.substring(VISIBLE_BASE_DIGITS);
    }
}
