package dev.nexora.customers.infrastructure.crypto;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import dev.nexora.customers.domain.model.Cpf;
import dev.nexora.customers.domain.port.CpfCipher;

/** Saida: IV de 12 bytes seguido do texto cifrado com a tag GCM; o IV viaja junto porque e novo a cada cifra. */
public class AesGcmCpfCipher implements CpfCipher {

    private static final String KEY_ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public AesGcmCpfCipher(byte[] key) {
        this.key = new SecretKeySpec(key, KEY_ALGORITHM);
    }

    @Override
    public byte[] encrypt(Cpf cpf) {
        byte[] iv = newIv();
        try {
            byte[] ciphertext = run(Cipher.ENCRYPT_MODE, iv, cpf.digits().getBytes(StandardCharsets.US_ASCII));
            return ByteBuffer.allocate(iv.length + ciphertext.length).put(iv).put(ciphertext).array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("falha ao cifrar o CPF", e);
        }
    }

    @Override
    public Cpf decrypt(byte[] encrypted) {
        if (encrypted.length <= IV_LENGTH_BYTES) {
            throw new CpfDecryptionException("curto demais para conter o IV");
        }
        byte[] iv = Arrays.copyOfRange(encrypted, 0, IV_LENGTH_BYTES);
        byte[] ciphertext = Arrays.copyOfRange(encrypted, IV_LENGTH_BYTES, encrypted.length);
        try {
            return new Cpf(new String(run(Cipher.DECRYPT_MODE, iv, ciphertext), StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new CpfDecryptionException(e);
        }
    }

    private byte[] newIv() {
        byte[] iv = new byte[IV_LENGTH_BYTES];
        random.nextBytes(iv);
        return iv;
    }

    private byte[] run(int mode, byte[] iv, byte[] input) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(mode, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
        return cipher.doFinal(input);
    }
}
