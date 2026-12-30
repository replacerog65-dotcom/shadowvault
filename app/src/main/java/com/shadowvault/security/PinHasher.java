package com.shadowvault.security;

import androidx.annotation.NonNull;
import org.mindrot.jbcrypt.BCrypt;

public final class PinHasher {
    private static final int ROUNDS = 10;

    private PinHasher() {}

    @NonNull
    public static String hash(@NonNull String pin) {
        return BCrypt.hashpw(pin, BCrypt.gensalt(ROUNDS));
    }

    public static boolean verify(@NonNull String pin, @NonNull String hash) {
        try {
            return BCrypt.checkpw(pin, hash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
