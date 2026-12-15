package dev.nexora.customers.domain.model;

import java.util.regex.Pattern;

import dev.nexora.customers.domain.exception.InvalidCpfException;

public final class Cpf {

    private static final Pattern ELEVEN_DIGITS = Pattern.compile("[0-9]{11}");
    private static final int BASE_DIGITS = 9;
    private static final int LAST_FIVE_START = 6;
    private static final int MODULUS = 11;
    private static final int REMAINDER_BELOW_WHICH_CHECK_DIGIT_IS_ZERO = 2;
    private static final String MASKED_PREFIX = "***.***.";

    private final String digits;

    public Cpf(String digits) {
        requireElevenDigits(digits);
        requireNotAllEqual(digits);
        requireValidCheckDigits(digits);
        this.digits = digits;
    }

    public String digits() {
        return digits;
    }

    public String lastFive() {
        return digits.substring(LAST_FIVE_START);
    }

    private static void requireElevenDigits(String candidate) {
        if (candidate == null || !ELEVEN_DIGITS.matcher(candidate).matches()) {
            throw new InvalidCpfException("CPF deve ter exatamente 11 digitos, sem mascara");
        }
    }

    /** Sequencias repetidas passam na conta do DV, mas a Receita nao as emite. */
    private static void requireNotAllEqual(String candidate) {
        if (candidate.chars().distinct().count() == 1) {
            throw new InvalidCpfException("CPF com todos os digitos iguais nao existe");
        }
    }

    private static void requireValidCheckDigits(String candidate) {
        String base = candidate.substring(0, BASE_DIGITS);
        int first = checkDigitOf(base);
        int second = checkDigitOf(base + first);
        if (!candidate.equals(base + first + second)) {
            throw new InvalidCpfException("CPF com digito verificador invalido");
        }
    }

    private static int checkDigitOf(String digitsSoFar) {
        int highestWeight = digitsSoFar.length() + 1;
        int weightedSum = 0;
        for (int position = 0; position < digitsSoFar.length(); position++) {
            weightedSum += Character.getNumericValue(digitsSoFar.charAt(position)) * (highestWeight - position);
        }
        int remainder = weightedSum % MODULUS;
        return remainder < REMAINDER_BELOW_WHICH_CHECK_DIGIT_IS_ZERO ? 0 : MODULUS - remainder;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Cpf cpf && digits.equals(cpf.digits);
    }

    @Override
    public int hashCode() {
        return digits.hashCode();
    }

    /** Mascarado: um Cpf em log ou mensagem de erro nao pode vazar o documento. */
    @Override
    public String toString() {
        String checkDigits = digits.substring(BASE_DIGITS);
        String visibleBase = digits.substring(LAST_FIVE_START, BASE_DIGITS);
        return MASKED_PREFIX + visibleBase + "-" + checkDigits;
    }
}
