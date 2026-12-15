package dev.nexora.customers.domain.port;

import dev.nexora.customers.domain.model.Cpf;

public interface CpfBlindIndex {

    byte[] hash(Cpf cpf);
}
