package com.example.model;

import androidx.annotation.Keep;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.ServerTimestamp;

@Keep
@IgnoreExtraProperties
public class Patient {
  @DocumentId private String patientId = "";
  private String userId = "";
  private String fullName = "";
  private String gender = "Female";
  private int age = 0;
  private String phone = "";
  private String ward = "Outpatient";
  private boolean admitted = false;
  @ServerTimestamp private Timestamp createdAt;
  @ServerTimestamp private Timestamp updatedAt;

  // Required public no-argument constructor for Cloud Firestore deserialization
  public Patient() {}

  public Patient(
      String patientId,
      String userId,
      String fullName,
      String gender,
      int age,
      String phone,
      String ward,
      boolean admitted) {
    this.patientId = patientId;
    this.userId = userId;
    this.fullName = fullName;
    this.gender = gender;
    this.age = age;
    this.phone = phone;
    this.ward = ward;
    this.admitted = admitted;
  }

  @DocumentId
  public String getPatientId() {
    return patientId != null ? patientId : "";
  }

  @DocumentId
  public void setPatientId(String patientId) {
    this.patientId = patientId != null ? patientId : "";
  }

  public String getUserId() {
    return userId != null ? userId : "";
  }

  public void setUserId(String userId) {
    this.userId = userId != null ? userId : "";
  }

  public String getFullName() {
    return fullName != null ? fullName : "";
  }

  public void setFullName(String fullName) {
    this.fullName = fullName != null ? fullName : "";
  }

  public String getGender() {
    return gender != null ? gender : "Female";
  }

  public void setGender(String gender) {
    this.gender = gender != null ? gender : "Female";
  }

  public int getAge() {
    return age;
  }

  public void setAge(int age) {
    this.age = age;
  }

  public String getPhone() {
    return phone != null ? phone : "";
  }

  public void setPhone(String phone) {
    this.phone = phone != null ? phone : "";
  }

  public String getWard() {
    return ward != null ? ward : "Outpatient";
  }

  public void setWard(String ward) {
    this.ward = ward != null ? ward : "Outpatient";
  }

  public boolean isAdmitted() {
    return admitted;
  }

  public void setAdmitted(boolean admitted) {
    this.admitted = admitted;
  }

  public Timestamp getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(Timestamp createdAt) {
    this.createdAt = createdAt;
  }

  public Timestamp getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Timestamp updatedAt) {
    this.updatedAt = updatedAt;
  }
}
