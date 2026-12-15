package dev.nexora.customers;

import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

import dev.nexora.customers.domain.exception.InvalidCpfException;
import dev.nexora.customers.domain.model.Cpf;

/** Testes que gravam e commitam precisam de CPF novo a cada execucao: o blind index e UNIQUE. */
final class CpfSamples {

    private static final int BASE_DIGITS_BOUND = 1_000_000_000;
    private static final int CHECK_DIGIT_COMBINATIONS = 100;

    private CpfSamples() {
    }

    static String randomValidCpf() {
        String base = "%09d".formatted(ThreadLocalRandom.current().nextInt(1, BASE_DIGITS_BOUND));
        return IntStream.range(0, CHECK_DIGIT_COMBINATIONS)
                .mapToObj(checkDigits -> base + "%02d".formatted(checkDigits))
                .filter(CpfSamples::isValid)
                .findFirst()
                .orElseThrow();
    }

    private static boolean isValid(String digits) {
        try {
            new Cpf(digits);
            return true;
        } catch (InvalidCpfException invalid) {
            return false;
        }
    }
}
