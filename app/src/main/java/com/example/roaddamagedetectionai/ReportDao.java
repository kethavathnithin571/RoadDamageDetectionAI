package com.example.roaddamagedetectionai;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ReportDao {
    @Insert
    void insertReport(Report report);

    @Query("SELECT * FROM reports ORDER BY id DESC")
    List<Report> getAllReports();
}