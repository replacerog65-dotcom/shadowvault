package com.shadowvault.data.local;

import android.content.Context;
import android.util.Base64;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import android.content.SharedPreferences;
import com.shadowvault.Constants;
import com.shadowvault.models.CallLog;
import com.shadowvault.models.Contact;
import com.shadowvault.models.Message;
import java.security.SecureRandom;
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory;

@Database(
        entities = {Contact.class, Message.class, CallLog.class},
        version = 3,
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase sInstance;

    public abstract ContactDao contactDao();
    public abstract MessageDao messageDao();
    public abstract CallLogDao callLogDao();

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE call_logs ADD COLUMN systemCallId INTEGER NOT NULL DEFAULT -1");
        }
    };

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE messages ADD COLUMN direction TEXT NOT NULL DEFAULT 'INCOMING'");
            db.execSQL("ALTER TABLE messages ADD COLUMN systemSmsId INTEGER NOT NULL DEFAULT -1");
            // Fix any rows written with the old SENDER_SELF sentinel
            db.execSQL("UPDATE messages SET direction='OUTGOING' WHERE senderNumber='SELF'");
        }
    };

    @NonNull
    public static AppDatabase getInstance(@NonNull Context context) {
        if (sInstance == null) {
            synchronized (AppDatabase.class) {
                if (sInstance == null) {
                    sInstance = build(context.getApplicationContext());
                }
            }
        }
        return sInstance;
    }

    private static AppDatabase build(@NonNull Context context) {
        try {
            byte[] passphrase = getOrCreatePassphrase(context);
            SupportOpenHelperFactory factory = new SupportOpenHelperFactory(passphrase);
            return Room.databaseBuilder(context, AppDatabase.class, Constants.DB_NAME)
                    .openHelperFactory(factory)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to open encrypted database", e);
        }
    }

    // Passphrase is a random 32-byte value stored in EncryptedSharedPreferences,
    // which is backed by an Android Keystore AES-256-GCM MasterKey.
    private static byte[] getOrCreatePassphrase(@NonNull Context context) throws Exception {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
        SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                Constants.PREF_DB,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM);

        String encoded = prefs.getString(Constants.PREF_DB_PASSPHRASE, null);
        if (encoded == null) {
            byte[] passphrase = new byte[32];
            new SecureRandom().nextBytes(passphrase);
            encoded = Base64.encodeToString(passphrase, Base64.NO_WRAP);
            prefs.edit().putString(Constants.PREF_DB_PASSPHRASE, encoded).apply();
        }
        return Base64.decode(encoded, Base64.NO_WRAP);
    }
}