package com.shadowvault.utils;

import androidx.annotation.NonNull;
import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;

public final class PhoneNumberUtils {
    private static final PhoneNumberUtil sUtil = PhoneNumberUtil.getInstance();

    private PhoneNumberUtils() {}

    @NonNull
    public static String normalize(@NonNull String rawNumber, @NonNull String defaultRegion) {
        try {
            Phonenumber.PhoneNumber parsed = sUtil.parse(rawNumber, defaultRegion);
            return sUtil.format(parsed, PhoneNumberUtil.PhoneNumberFormat.E164);
        } catch (NumberParseException e) {
            String stripped = rawNumber.replaceAll("[\\s\\-().]+", "");
            if (stripped.startsWith("0")) {
                stripped = "+255" + stripped.substring(1);
            }
            return stripped;
        }
    }

    public static boolean isMatch(@NonNull String a, @NonNull String b) {
        try {
            String normA = normalize(a, "TZ");
            String normB = normalize(b, "TZ");
            return normA.equals(normB);
        } catch (Exception e) {
            return false;
        }
    }
}
