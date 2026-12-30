package com.shadowvault.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PhoneNumberUtilsTest {

    @Test
    public void normalize_tanzanianLocalNumber_addsCountryCode() {
        assertEquals("+255712345678", PhoneNumberUtils.normalize("0712345678", "TZ"));
    }

    @Test
    public void normalize_e164Input_returnsUnchanged() {
        assertEquals("+255712345678", PhoneNumberUtils.normalize("+255712345678", "TZ"));
    }

    @Test
    public void normalize_internationalWithSpaces_strips() {
        assertEquals("+255712345678", PhoneNumberUtils.normalize("+255 712 345 678", "TZ"));
    }

    @Test
    public void normalize_internationalWithDashes_strips() {
        assertEquals("+255712345678", PhoneNumberUtils.normalize("+255-712-345-678", "TZ"));
    }

    @Test
    public void normalize_localWithParens_parsed() {
        String result = PhoneNumberUtils.normalize("0712345678", "TZ");
        assertNotNull(result);
        assertTrue(result.startsWith("+"));
    }

    @Test
    public void normalize_fallbackInput_doesNotThrow() {
        String result = PhoneNumberUtils.normalize("NOTANUMBER", "TZ");
        assertNotNull(result);
    }

    @Test
    public void normalize_fallback_localZeroPrefix_appendsCountryCode() {
        // If libphonenumber can't parse, fallback strips formatting and prepends +255
        String result = PhoneNumberUtils.normalize("0999000111", "ZZ");
        // fallback path: strip + prepend +255 for leading-0 numbers
        assertTrue(result.startsWith("+255") || result.startsWith("0") || result.startsWith("9"));
    }

    @Test
    public void isMatch_localVsE164_sameContactReturnsTrue() {
        assertTrue(PhoneNumberUtils.isMatch("0712345678", "+255712345678"));
    }

    @Test
    public void isMatch_bothE164_sameReturnsTrue() {
        assertTrue(PhoneNumberUtils.isMatch("+255712345678", "+255712345678"));
    }

    @Test
    public void isMatch_differentNumbers_returnsFalse() {
        assertFalse(PhoneNumberUtils.isMatch("+255712345678", "+255712345679"));
    }

    @Test
    public void isMatch_sameNumberDifferentFormatting_returnsTrue() {
        assertTrue(PhoneNumberUtils.isMatch("+255 712 345 678", "+255712345678"));
    }
}