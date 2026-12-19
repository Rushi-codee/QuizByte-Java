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
}
