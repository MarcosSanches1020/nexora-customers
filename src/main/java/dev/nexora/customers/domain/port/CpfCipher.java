package dev.nexora.customers.domain.port;

import dev.nexora.customers.domain.model.Cpf;

public interface CpfCipher {

    byte[] encrypt(Cpf cpf);

    Cpf decrypt(byte[] encrypted);
}
