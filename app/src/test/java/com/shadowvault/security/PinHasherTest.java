package com.shadowvault.security;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PinHasherTest {

    @Test
    public void hash_returnsNonNull() {
        assertNotNull(PinHasher.hash("1234"));
    }

    @Test
    public void hash_producesBcryptFormat() {
        String hash = PinHasher.hash("1234");
        assertTrue("Hash must be bcrypt $2a$", hash.startsWith("$2a$"));
    }

    @Test
    public void hash_sameInputProducesDifferentHashes() {
        assertNotEquals(PinHasher.hash("1234"), PinHasher.hash("1234"));
    }

    @Test
    public void verify_correctPinReturnsTrue() {
        String hash = PinHasher.hash("1234");
        assertTrue(PinHasher.verify("1234", hash));
    }

    @Test
    public void verify_wrongPinReturnsFalse() {
        String hash = PinHasher.hash("1234");
        assertFalse(PinHasher.verify("9999", hash));
    }

    @Test
    public void verify_emptyPinAgainstHashReturnsFalse() {
        String hash = PinHasher.hash("1234");
        assertFalse(PinHasher.verify("", hash));
    }

    @Test
    public void verify_invalidHashReturnsFalse() {
        assertFalse(PinHasher.verify("1234", "not-a-valid-bcrypt-hash"));
    }

    @Test
    public void hash_varyingLengthPinsSucceed() {
        for (int len = 1; len <= 8; len++) {
            String pin = "1".repeat(len);
            String hash = PinHasher.hash(pin);
            assertTrue(PinHasher.verify(pin, hash));
        }
    }
}