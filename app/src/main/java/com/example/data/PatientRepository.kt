package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Patient
import com.example.model.PatientValidator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DuplicatePatientException(message: String) : Exception(message)

class PatientNotFoundException(message: String) : Exception(message)

class PatientRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Staff must sign in with Google before accessing the register.")
  }

  fun observePatients(userId: String, wardFilter: String? = null): Flow<List<Patient>> = flow {
    val activeUid = requireUserId()
    check(activeUid == userId) { "Signed-in user changed; refusing cross-user query." }

    val baseQuery = db.collection(COLLECTION_PATIENTS).whereEqualTo("userId", userId)
    val query =
      if (wardFilter.isNullOrBlank()) {
        baseQuery
      } else {
        baseQuery.whereEqualTo("ward", wardFilter)
      }

    emitAll(
      query
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(
              Patient::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .sortedBy { it.patientId }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, COLLECTION_PATIENTS)
          }
          throw error
        }
    )
  }

  suspend fun getPatientById(userId: String, rawPatientId: String): Result<Patient?> {
    val patientId = rawPatientId.trim().uppercase()
    val path = "$COLLECTION_PATIENTS/$patientId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed; refusing read." }
      val idError = PatientValidator.validatePatientIdOnly(patientId)
      require(idError == null) { idError ?: "Invalid patient ID" }

      val snapshot = db.collection(COLLECTION_PATIENTS).document(patientId).get().await()
      if (!snapshot.exists()) {
        Result.success(null)
      } else {
        val patient =
          snapshot.toObject(
            Patient::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        if (patient != null && patient.userId != uid) {
          Result.failure(SecurityException("Patient record belongs to another staff register."))
        } else {
          Result.success(patient)
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, path)
      Result.failure(e)
    }
  }

  suspend fun registerPatient(
    patientId: String,
    fullName: String,
    gender: String,
    age: Int,
    phone: String,
    ward: String,
    admitted: Boolean,
  ): Result<Unit> {
    val normalizedId = patientId.trim().uppercase()
    val path = "$COLLECTION_PATIENTS/$normalizedId"
    return try {
      val uid = requireUserId()
      val validation =
        PatientValidator.validate(
          patientId = normalizedId,
          fullName = fullName,
          gender = gender,
          ageInput = age.toString(),
          phone = phone,
          ward = ward,
        )
      require(validation.isValid) {
        validation.patientIdError
          ?: validation.fullNameError
          ?: validation.ageError
          ?: validation.phoneError
          ?: validation.genderError
          ?: validation.wardError
          ?: "Invalid patient details"
      }

      val docRef = db.collection(COLLECTION_PATIENTS).document(validation.normalizedId)
      val existing = docRef.get().await()
      if (existing.exists()) {
        return Result.failure(
          DuplicatePatientException(
            "${validation.normalizedId} already exists. Tap Update to edit."
          )
        )
      }

      val payload =
        mapOf(
          "userId" to uid,
          "fullName" to validation.normalizedName,
          "gender" to gender,
          "age" to validation.parsedAge.toLong(),
          "phone" to validation.normalizedPhone,
          "ward" to ward,
          "admitted" to admitted,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updatePatient(
    patientId: String,
    fullName: String,
    gender: String,
    age: Int,
    phone: String,
    ward: String,
    admitted: Boolean,
  ): Result<Unit> {
    val normalizedId = patientId.trim().uppercase()
    val path = "$COLLECTION_PATIENTS/$normalizedId"
    return try {
      val uid = requireUserId()
      val validation =
        PatientValidator.validate(
          patientId = normalizedId,
          fullName = fullName,
          gender = gender,
          ageInput = age.toString(),
          phone = phone,
          ward = ward,
        )
      require(validation.isValid) {
        validation.patientIdError
          ?: validation.fullNameError
          ?: validation.ageError
          ?: validation.phoneError
          ?: validation.genderError
          ?: validation.wardError
          ?: "Invalid patient details"
      }

      val docRef = db.collection(COLLECTION_PATIENTS).document(validation.normalizedId)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        return Result.failure(
          PatientNotFoundException(
            "${validation.normalizedId} not found. Register first."
          )
        )
      }
      if (existing.getString("userId") != uid) {
        return Result.failure(SecurityException("You can only update your own registered records."))
      }

      docRef
        .update(
          mapOf(
            "fullName" to validation.normalizedName,
            "gender" to gender,
            "age" to validation.parsedAge.toLong(),
            "phone" to validation.normalizedPhone,
            "ward" to ward,
            "admitted" to admitted,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deletePatient(rawPatientId: String): Result<Unit> {
    val patientId = rawPatientId.trim().uppercase()
    val path = "$COLLECTION_PATIENTS/$patientId"
    return try {
      val uid = requireUserId()
      val idError = PatientValidator.validatePatientIdOnly(patientId)
      require(idError == null) { idError ?: "Invalid patient ID" }

      val docRef = db.collection(COLLECTION_PATIENTS).document(patientId)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        return Result.failure(
          PatientNotFoundException("Patient ID $patientId does not exist.")
        )
      }
      if (existing.getString("userId") != uid) {
        return Result.failure(SecurityException("You can only delete your own registered records."))
      }

      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  companion object {
    const val COLLECTION_PATIENTS = "patients"
  }
}
