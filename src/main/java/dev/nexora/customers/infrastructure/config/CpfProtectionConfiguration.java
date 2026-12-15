package dev.nexora.customers.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.nexora.customers.domain.port.CpfBlindIndex;
import dev.nexora.customers.domain.port.CpfCipher;
import dev.nexora.customers.infrastructure.crypto.AesGcmCpfCipher;
import dev.nexora.customers.infrastructure.crypto.HmacSha256CpfBlindIndex;

@Configuration(proxyBeanMethods = false)
public class CpfProtectionConfiguration {

    static final String ENCRYPTION_KEY = "CUSTOMERS_CPF_ENCRYPTION_KEY";
    static final String HASH_PEPPER = "CUSTOMERS_CPF_HASH_PEPPER";

    @Bean
    CpfCipher cpfCipher(@Value("${" + ENCRYPTION_KEY + "}") String encryptionKey) {
        return new AesGcmCpfCipher(Base64Secret.decode256Bit(ENCRYPTION_KEY, encryptionKey));
    }

    @Bean
    CpfBlindIndex cpfBlindIndex(@Value("${" + HASH_PEPPER + "}") String hashPepper) {
        return new HmacSha256CpfBlindIndex(Base64Secret.decode256Bit(HASH_PEPPER, hashPepper));
    }
}
