package com.example.quizbyte.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.quizbyte.data.entity.Certificate;

import java.util.List;

@Dao
public interface CertificateDao {

    @Insert
    long insert(Certificate certificate);

    @Query("SELECT * FROM certificates WHERE userId = :userId ORDER BY issuedAt DESC")
    LiveData<List<Certificate>> getCertificatesForUser(int userId);

    @Query("SELECT * FROM certificates WHERE userId = :userId ORDER BY issuedAt DESC")
    List<Certificate> getCertificatesForUserSync(int userId);

    @Query("SELECT * FROM certificates WHERE id = :certificateId AND userId = :userId LIMIT 1")
    LiveData<Certificate> getByIdForUser(int certificateId, int userId);

    @Query("SELECT * FROM certificates WHERE id = :certificateId AND userId = :userId LIMIT 1")
    Certificate getByIdForUserSync(int certificateId, int userId);
}
