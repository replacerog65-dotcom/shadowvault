package com.shadowvault.security;

import org.junit.Test;

import java.util.Base64;

import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CipherHelperTest {

    private static SecretKey generateKey() throws Exception {
        KeyGenerator gen = KeyGenerator.getInstance("AES");
        gen.init(256);
        return gen.generateKey();
    }

    @Test
    public void encryptDecrypt_roundTrip() throws Exception {
        SecretKey key = generateKey();
        String original = "Hello, ShadowVault!";
        assertEquals(original, CipherHelper.decrypt(CipherHelper.encrypt(original, key), key));
    }

    @Test
    public void encryptDecrypt_emptyString() throws Exception {
        SecretKey key = generateKey();
        assertEquals("", CipherHelper.decrypt(CipherHelper.encrypt("", key), key));
    }

    @Test
    public void encryptDecrypt_unicodeContent() throws Exception {
        SecretKey key = generateKey();
        String original = "Habari äöü€";
        assertEquals(original, CipherHelper.decrypt(CipherHelper.encrypt(original, key), key));
    }

    @Test
    public void encrypt_sameInputProducesDifferentCiphertexts() throws Exception {
        SecretKey key = generateKey();
        String c1 = CipherHelper.encrypt("test", key);
        String c2 = CipherHelper.encrypt("test", key);
        assertNotEquals("Different IVs must produce different ciphertexts", c1, c2);
    }

    @Test
    public void encrypt_outputIsValidBase64() throws Exception {
        SecretKey key = generateKey();
        String encrypted = CipherHelper.encrypt("test message", key);
        assertNotNull(Base64.getDecoder().decode(encrypted));
    }

    @Test
    public void encrypt_outputLongerThanInput() throws Exception {
        SecretKey key = generateKey();
        String plain = "hi";
        String encrypted = CipherHelper.encrypt(plain, key);
        // IV (12 bytes) + GCM tag (16 bytes) overhead always exceeds 2-char input
        assertTrue(encrypted.length() > plain.length());
    }

    @Test
    public void decrypt_wrongKeyThrowsException() throws Exception {
        SecretKey key1 = generateKey();
        SecretKey key2 = generateKey();
        String encrypted = CipherHelper.encrypt("secret", key1);
        try {
            CipherHelper.decrypt(encrypted, key2);
            fail("Expected an exception when decrypting with wrong key");
        } catch (Exception expected) {
            // pass — GCM authentication tag mismatch
        }
    }
}