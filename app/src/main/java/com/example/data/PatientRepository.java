package com.example.data;

import android.content.Context;
import androidx.annotation.Nullable;
import com.example.R;
import com.example.data.FirestoreErrorHandler.OperationType;
import com.example.model.Patient;
import com.example.model.PatientValidator;
import com.example.model.PatientValidator.ValidationResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PatientRepository {

  public static final String COLLECTION_PATIENTS = "patients";

  private final FirebaseFirestore db;
  private final FirebaseAuth auth;

  public interface PatientsListener {
    void onPatientsUpdated(List<Patient> patients);

    void onError(String message);
  }

  public interface PatientCallback {
    void onSuccess(@Nullable Patient patient);

    void onError(String message);
  }

  public interface ActionCallback {
    void onSuccess();

    void onError(String message);
  }

  public PatientRepository(Context context) {
    this(
        FirebaseFirestore.getInstance(
            context.getApplicationContext().getString(R.string.firestore_database_id)),
        FirebaseAuth.getInstance());
  }

  public PatientRepository(FirebaseFirestore db, FirebaseAuth auth) {
    this.db = db;
    this.auth = auth;
  }

  private String requireUserId() {
    FirebaseUser user = auth.getCurrentUser();
    if (user == null || user.getUid().isEmpty()) {
      throw new IllegalStateException("Staff must sign in with Google before accessing Firestore.");
    }
    return user.getUid();
  }

  public ListenerRegistration observePatients(
      String userId, @Nullable String wardFilter, PatientsListener listener) {
    String activeUid = requireUserId();
    if (!activeUid.equals(userId)) {
      throw new IllegalStateException("Signed-in user changed; refusing cross-user query.");
    }

    Query query = db.collection(COLLECTION_PATIENTS).whereEqualTo("userId", userId);
    if (wardFilter != null && !wardFilter.isEmpty()) {
      query = query.whereEqualTo("ward", wardFilter);
    }

    return query.addSnapshotListener(
        (snapshots, error) -> {
          if (error != null) {
            FirebaseUser current = auth.getCurrentUser();
            if (current != null && userId.equals(current.getUid())) {
              FirestoreErrorHandler.handleFirestoreError(
                  error, OperationType.LIST, COLLECTION_PATIENTS);
              String msg = error.getLocalizedMessage();
              listener.onError(msg != null ? msg : "Failed to load patient register.");
            }
            return;
          }
          if (snapshots != null) {
            List<Patient> list =
                snapshots.toObjects(
                    Patient.class, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
            Collections.sort(
                list,
                new Comparator<Patient>() {
                  @Override
                  public int compare(Patient a, Patient b) {
                    return a.getPatientId().compareTo(b.getPatientId());
                  }
                });
            listener.onPatientsUpdated(list);
          }
        });
  }

  public void getPatientById(String userId, String rawPatientId, PatientCallback callback) {
    final String uid;
    try {
      uid = requireUserId();
    } catch (Exception e) {
      callback.onError(e.getMessage());
      return;
    }
    if (!uid.equals(userId)) {
      callback.onError("Signed-in user changed; refusing read.");
      return;
    }

    String patientId = rawPatientId == null ? "" : rawPatientId.trim().toUpperCase(Locale.ROOT);
    String idError = PatientValidator.validatePatientIdOnly(patientId);
    if (idError != null) {
      callback.onError(idError);
      return;
    }

    final String path = COLLECTION_PATIENTS + "/" + patientId;
    db.collection(COLLECTION_PATIENTS)
        .document(patientId)
        .get()
        .addOnSuccessListener(
            snapshot -> {
              if (!snapshot.exists()) {
                callback.onSuccess(null);
                return;
              }
              Patient patient =
                  snapshot.toObject(
                      Patient.class, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
              if (patient != null && !uid.equals(patient.getUserId())) {
                callback.onError("Patient record belongs to another staff register.");
                return;
              }
              callback.onSuccess(patient);
            })
        .addOnFailureListener(
            e -> {
              FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path);
              callback.onError(
                  e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Search failed.");
            });
  }

  public void registerPatient(
      String patientId,
      String fullName,
      String gender,
      int age,
      String phone,
      String ward,
      boolean admitted,
      ActionCallback callback) {

    final String uid;
    try {
      uid = requireUserId();
    } catch (Exception e) {
      callback.onError(e.getMessage());
      return;
    }

    ValidationResult validation =
        PatientValidator.validate(
            patientId, fullName, gender, String.valueOf(age), phone, ward);
    if (!validation.isValid) {
      callback.onError(firstValidationError(validation));
      return;
    }

    final String path = COLLECTION_PATIENTS + "/" + validation.normalizedId;
    final DocumentReference docRef =
        db.collection(COLLECTION_PATIENTS).document(validation.normalizedId);

    docRef
        .get()
        .addOnSuccessListener(
            existing -> {
              if (existing.exists()) {
                callback.onError(
                    validation.normalizedId + " already exists. Tap Update to edit.");
                return;
              }

              Map<String, Object> payload = new HashMap<>();
              payload.put("userId", uid);
              payload.put("fullName", validation.normalizedName);
              payload.put("gender", gender);
              payload.put("age", validation.parsedAge);
              payload.put("phone", validation.normalizedPhone);
              payload.put("ward", ward);
              payload.put("admitted", admitted);
              payload.put("createdAt", FieldValue.serverTimestamp());
              payload.put("updatedAt", FieldValue.serverTimestamp());

              docRef
                  .set(payload)
                  .addOnSuccessListener(unused -> callback.onSuccess())
                  .addOnFailureListener(
                      e -> {
                        FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path);
                        callback.onError(
                            e.getLocalizedMessage() != null
                                ? e.getLocalizedMessage()
                                : "Registration failed.");
                      });
            })
        .addOnFailureListener(
            e -> {
              FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path);
              callback.onError(
                  e.getLocalizedMessage() != null
                      ? e.getLocalizedMessage()
                      : "Registration failed.");
            });
  }

  public void updatePatient(
      String patientId,
      String fullName,
      String gender,
      int age,
      String phone,
      String ward,
      boolean admitted,
      ActionCallback callback) {

    final String uid;
    try {
      uid = requireUserId();
    } catch (Exception e) {
      callback.onError(e.getMessage());
      return;
    }

    ValidationResult validation =
        PatientValidator.validate(
            patientId, fullName, gender, String.valueOf(age), phone, ward);
    if (!validation.isValid) {
      callback.onError(firstValidationError(validation));
      return;
    }

    final String path = COLLECTION_PATIENTS + "/" + validation.normalizedId;
    final DocumentReference docRef =
        db.collection(COLLECTION_PATIENTS).document(validation.normalizedId);

    docRef
        .get()
        .addOnSuccessListener(
            existing -> {
              if (!existing.exists()) {
                callback.onError(validation.normalizedId + " not found. Register first.");
                return;
              }
              if (!uid.equals(existing.getString("userId"))) {
                callback.onError("You can only update your own registered records.");
                return;
              }

              Map<String, Object> updates = new HashMap<>();
              updates.put("fullName", validation.normalizedName);
              updates.put("gender", gender);
              updates.put("age", validation.parsedAge);
              updates.put("phone", validation.normalizedPhone);
              updates.put("ward", ward);
              updates.put("admitted", admitted);
              updates.put("updatedAt", FieldValue.serverTimestamp());

              docRef
                  .update(updates)
                  .addOnSuccessListener(unused -> callback.onSuccess())
                  .addOnFailureListener(
                      e -> {
                        FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path);
                        callback.onError(
                            e.getLocalizedMessage() != null
                                ? e.getLocalizedMessage()
                                : "Update failed.");
                      });
            })
        .addOnFailureListener(
            e -> {
              FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path);
              callback.onError(
                  e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Update failed.");
            });
  }

  public void deletePatient(String rawPatientId, ActionCallback callback) {
    final String uid;
    try {
      uid = requireUserId();
    } catch (Exception e) {
      callback.onError(e.getMessage());
      return;
    }

    String patientId = rawPatientId == null ? "" : rawPatientId.trim().toUpperCase(Locale.ROOT);
    String idError = PatientValidator.validatePatientIdOnly(patientId);
    if (idError != null) {
      callback.onError(idError);
      return;
    }

    final String path = COLLECTION_PATIENTS + "/" + patientId;
    final DocumentReference docRef = db.collection(COLLECTION_PATIENTS).document(patientId);

    docRef
        .get()
        .addOnSuccessListener(
            existing -> {
              if (!existing.exists()) {
                callback.onError(patientId + " does not exist.");
                return;
              }
              if (!uid.equals(existing.getString("userId"))) {
                callback.onError("You can only delete your own registered records.");
                return;
              }
              docRef
                  .delete()
                  .addOnSuccessListener(unused -> callback.onSuccess())
                  .addOnFailureListener(
                      e -> {
                        FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path);
                        callback.onError(
                            e.getLocalizedMessage() != null
                                ? e.getLocalizedMessage()
                                : "Delete failed.");
                      });
            })
        .addOnFailureListener(
            e -> {
              FirestoreErrorHandler.handleFirestoreError(e, OperationType.GET, path);
              callback.onError(
                  e.getLocalizedMessage() != null ? e.getLocalizedMessage() : "Delete failed.");
            });
  }

  private static String firstValidationError(ValidationResult v) {
    if (v.patientIdError != null) return v.patientIdError;
    if (v.fullNameError != null) return v.fullNameError;
    if (v.ageError != null) return v.ageError;
    if (v.phoneError != null) return v.phoneError;
    if (v.genderError != null) return v.genderError;
    if (v.wardError != null) return v.wardError;
    return "Invalid patient details";
  }
}
