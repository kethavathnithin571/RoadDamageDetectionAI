package com.example.roaddamagedetectionai;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "reports")
public class Report {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private String damageType;
    private float confidence;
    private String severity;
    private String imageUri;

    public Report(String damageType, float confidence, String severity, String imageUri) {
        this.damageType = damageType;
        this.confidence = confidence;
        this.severity = severity;
        this.imageUri = imageUri;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getDamageType() { return damageType; }
    public float getConfidence() { return confidence; }
    public String getSeverity() { return severity; }
    public String getImageUri() { return imageUri; }
}