package com.shadowvault;

public final class Constants {
    private Constants() {}

    public static final String DB_KEY_ALIAS = "shadowvault_db_key";
    public static final String DB_NAME = "shadowvault.db";
    public static final String PREF_DB_PASSPHRASE = "db_pass";
    public static final String PREF_DB = "sv_db_prefs";

    public static final String FIRESTORE_USERS = "users";
    public static final String FIRESTORE_CONTACTS = "protected_contacts";
    public static final String FIRESTORE_FIELD_PIN_HASH = "pin_hash";

    public static final long SPLASH_DELAY_MS = 1800;
    public static final int PIN_LENGTH = 4;
    public static final int MAX_PIN_ATTEMPTS = 5;
    public static final long PIN_LOCKOUT_MS = 30_000;
    public static final long DEFAULT_AUTO_LOCK_MS = 60_000;
    public static final int MIN_PASSWORD_LENGTH = 8;

    // SMS interception
    public static final long SMS_LOOKUP_TIMEOUT_MS = 200;

    // Call interception
    public static final long CALL_LOOKUP_TIMEOUT_MS    = 200;
    public static final long CALL_DURATION_READ_DELAY_MS = 1500; // allows system call log to settle
    public static final String CALL_TYPE_INCOMING = "INCOMING";
    public static final String CALL_TYPE_OUTGOING = "OUTGOING";
    public static final String CALL_TYPE_MISSED = "MISSED";

    // Notification channels
    public static final String CHANNEL_ID_VAULT_MONITOR = "vault_monitor";
    public static final String CHANNEL_ID_VAULT_ALERTS = "vault_alerts";

    // Notification IDs
    public static final int NOTIFICATION_ID_FOREGROUND_SERVICE = 1;
    public static final int NOTIFICATION_ID_NEW_MESSAGE = 2;

    // Message direction
    public static final String DIRECTION_INCOMING        = "INCOMING";
    public static final String DIRECTION_OUTGOING        = "OUTGOING";
    public static final String DIRECTION_OUTGOING_FAILED = "OUTGOING_FAILED";

    // Broadcast actions
    public static final String ACTION_SMS_SENT   = "com.shadowvault.SMS_SENT";
    public static final String EXTRA_MESSAGE_ID  = "message_id";

    // Preferences
    public static final String PREF_ONBOARDING_DONE = "onboarding_done";
    public static final String PREF_AUTO_LOCK_SECONDS = "auto_lock_seconds";
    public static final String PREF_THEME = "theme";
    public static final String PREF_BIOMETRICS_ENABLED = "biometrics_enabled";
    public static final String PREF_CHANGE_PIN = "change_pin";

    // Default auto-lock in seconds (matches DEFAULT_AUTO_LOCK_MS)
    public static final int DEFAULT_AUTO_LOCK_SECONDS = 60;
}
