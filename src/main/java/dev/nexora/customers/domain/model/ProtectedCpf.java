package dev.nexora.customers.domain.model;

/** O que se grava do CPF: o blind index sustenta UNIQUE e busca, a cifra permite ler de volta. */
public record ProtectedCpf(byte[] blindIndex, byte[] ciphertext) {
}
