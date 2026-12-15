package dev.nexora.customers.domain.model;

import java.util.regex.Pattern;

/** String.strip() nao conhece NBSP nem largura zero; o \s do Postgres depende do locale. */
final class UnicodeText {

    private static final Pattern ZERO_WIDTH_CHARACTERS = Pattern.compile("[\\u200B\\u200C\\u200D\\u2060\\uFEFF]");
    private static final Pattern SPACES_AT_THE_ENDS = Pattern.compile("^[\\s\\p{Z}]+|[\\s\\p{Z}]+$");
    private static final Pattern ANY_SPACE = Pattern.compile("[\\s\\p{Z}]");

    private UnicodeText() {
    }

    static String withoutZeroWidthCharacters(String text) {
        return ZERO_WIDTH_CHARACTERS.matcher(text).replaceAll("");
    }

    static String stripSpaces(String text) {
        return SPACES_AT_THE_ENDS.matcher(text).replaceAll("");
    }

    static boolean containsSpace(String text) {
        return ANY_SPACE.matcher(text).find();
    }
}
