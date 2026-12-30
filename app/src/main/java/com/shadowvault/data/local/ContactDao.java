package com.shadowvault.data.local;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.shadowvault.models.Contact;
import java.util.List;

@Dao
public interface ContactDao {
    @Insert
    long insert(@NonNull Contact contact);

    @Update
    void update(@NonNull Contact contact);

    @Delete
    void delete(@NonNull Contact contact);

    @Query("SELECT * FROM protected_contacts ORDER BY displayName ASC")
    LiveData<List<Contact>> getAll();

    @Query("SELECT * FROM protected_contacts WHERE id = :id")
    LiveData<Contact> getById(int id);

    @Query("SELECT * FROM protected_contacts WHERE phoneNumber = :phoneNumber LIMIT 1")
    @androidx.annotation.Nullable
    Contact findByPhoneNumber(@androidx.annotation.NonNull String phoneNumber);

    @Query("DELETE FROM protected_contacts")
    void deleteAll();
}
