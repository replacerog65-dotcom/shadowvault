package com.shadowvault.utils;

import androidx.annotation.NonNull;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private DateUtils() {}

    /** "Today 14:32", "Mon", or "12 Jan" — for conversation list timestamps. */
    @NonNull
    public static String formatConversationTimestamp(long timestamp) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(timestamp);
        if (isSameDay(now, then)) {
            return "Today " + new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(timestamp));
        }
        if (isWithinDays(now, then, 7)) {
            return new SimpleDateFormat("EEE", Locale.getDefault()).format(new Date(timestamp));
        }
        return new SimpleDateFormat("dd MMM", Locale.getDefault()).format(new Date(timestamp));
    }

    /** "Today", "Yesterday", "12 Jan 2026" — for date separator chips in the thread. */
    @NonNull
    public static String formatDateSeparator(long timestamp) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(timestamp);
        if (isSameDay(now, then)) return "Today";
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (isSameDay(yesterday, then)) return "Yesterday";
        return new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date(timestamp));
    }

    /** "14:32" — for bubble timestamps inside the thread. */
    @NonNull
    public static String formatBubbleTime(long timestamp) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(timestamp));
    }

    private static boolean isSameDay(@NonNull Calendar a, @NonNull Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private static boolean isWithinDays(@NonNull Calendar now, @NonNull Calendar then, int days) {
        Calendar boundary = Calendar.getInstance();
        boundary.add(Calendar.DAY_OF_YEAR, -days);
        return then.after(boundary);
    }
}