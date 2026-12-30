package com.shadowvault.utils;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DateUtilsTest {

    // ── formatConversationTimestamp ────────────────────────────────────────────

    @Test
    public void formatConversationTimestamp_now_startsWithToday() {
        String result = DateUtils.formatConversationTimestamp(System.currentTimeMillis());
        assertTrue(result.startsWith("Today "));
    }

    @Test
    public void formatConversationTimestamp_today_containsHhMm() {
        String result = DateUtils.formatConversationTimestamp(System.currentTimeMillis());
        // "Today HH:mm" — the time portion must match HH:mm
        String timePart = result.substring("Today ".length());
        assertTrue(timePart.matches("\\d{2}:\\d{2}"));
    }

    @Test
    public void formatConversationTimestamp_threeDaysAgo_returnsWeekday() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -3);
        String result = DateUtils.formatConversationTimestamp(cal.getTimeInMillis());
        // Should be a short weekday abbreviation, not "Today" prefix or a date with space
        assertFalse(result.startsWith("Today"));
        // Weekday abbreviations are 2–3 chars (locale-dependent, but always short)
        assertTrue(result.length() >= 2 && result.length() <= 4);
    }

    @Test
    public void formatConversationTimestamp_tenDaysAgo_returnsDayMonth() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -10);
        String result = DateUtils.formatConversationTimestamp(cal.getTimeInMillis());
        // "dd MMM" contains a space and no colon
        assertTrue(result.contains(" "));
        assertFalse(result.contains(":"));
    }

    // ── formatDateSeparator ────────────────────────────────────────────────────

    @Test
    public void formatDateSeparator_now_returnsToday() {
        assertEquals("Today", DateUtils.formatDateSeparator(System.currentTimeMillis()));
    }

    @Test
    public void formatDateSeparator_yesterday_returnsYesterday() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        cal.set(Calendar.MINUTE, 0);
        assertEquals("Yesterday", DateUtils.formatDateSeparator(cal.getTimeInMillis()));
    }

    @Test
    public void formatDateSeparator_twoDaysAgo_returnsFullDate() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -2);
        String result = DateUtils.formatDateSeparator(cal.getTimeInMillis());
        // "dd MMM yyyy" format — contains two spaces and a 4-digit year
        assertTrue(result.matches("\\d{2} [A-Za-z]{3} \\d{4}"));
    }

    @Test
    public void formatDateSeparator_pastYear_includesYear() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, -1);
        String result = DateUtils.formatDateSeparator(cal.getTimeInMillis());
        assertTrue(result.contains(String.valueOf(cal.get(Calendar.YEAR))));
    }

    // ── formatBubbleTime ───────────────────────────────────────────────────────

    @Test
    public void formatBubbleTime_returnsHhMmFormat() {
        String result = DateUtils.formatBubbleTime(System.currentTimeMillis());
        assertTrue(result.matches("\\d{2}:\\d{2}"));
    }

    @Test
    public void formatBubbleTime_specificTimestamp() {
        // Fix a calendar at 09:05 and verify the output
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 9);
        cal.set(Calendar.MINUTE, 5);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        String result = DateUtils.formatBubbleTime(cal.getTimeInMillis());
        assertEquals("09:05", result);
    }
}