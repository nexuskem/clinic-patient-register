package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class Gender(val label: String) {
  FEMALE("Female"),
  MALE("Male");

  companion object {
    fun fromLabel(raw: String): Gender =
      entries.firstOrNull { it.label == raw } ?: FEMALE
  }
}

enum class Ward(val label: String) {
  OUTPATIENT("Outpatient"),
  MATERNITY("Maternity"),
  PAEDIATRICS("Paediatrics"),
  SURGICAL("Surgical");

  companion object {
    const val ALL_WARDS_LABEL = "All Wards"
    val allLabels: List<String> = entries.map { it.label }
    val filterOptions: List<String> = listOf(ALL_WARDS_LABEL) + allLabels

    fun fromLabel(raw: String): Ward =
      entries.firstOrNull { it.label == raw } ?: OUTPATIENT
  }
}

@Keep
@IgnoreExtraProperties
data class Patient(
  @DocumentId val patientId: String = "",
  val userId: String = "",
  val fullName: String = "",
  val gender: String = Gender.FEMALE.label,
  val age: Long = 0L,
  val phone: String = "",
  val ward: String = Ward.OUTPATIENT.label,
  val admitted: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val ageInt: Int
    get() = age.toInt()
}

data class PatientValidationResult(
  val isValid: Boolean,
  val patientIdError: String? = null,
  val fullNameError: String? = null,
  val ageError: String? = null,
  val phoneError: String? = null,
  val genderError: String? = null,
  val wardError: String? = null,
  val normalizedId: String = "",
  val normalizedName: String = "",
  val parsedAge: Int = 0,
  val normalizedPhone: String = "",
)

object PatientValidator {
  private val PATIENT_ID_REGEX = Regex("^P\\d{4}$")
  private val PHONE_REGEX = Regex("^(07|01)\\d{8}$")

  fun validatePatientIdOnly(rawId: String): String? {
    val trimmed = rawId.trim().uppercase()
    return when {
      trimmed.isEmpty() -> "Patient ID is required (e.g. P0001)"
      !PATIENT_ID_REGEX.matches(trimmed) -> "Format must be P followed by 4 digits (e.g. P0001)"
      else -> null
    }
  }

  fun validate(
    patientId: String,
    fullName: String,
    gender: String,
    ageInput: String,
    phone: String,
    ward: String,
  ): PatientValidationResult {
    val normalizedId = patientId.trim().uppercase()
    val normalizedName = fullName.trim()
    val normalizedPhone = phone.trim().replace(" ", "")
    val trimmedAge = ageInput.trim()

    val patientIdError = validatePatientIdOnly(normalizedId)

    val fullNameError =
      when {
        normalizedName.isEmpty() -> "Full name is required"
        normalizedName.length < 3 -> "Full name must be at least 3 characters"
        normalizedName.length > 100 -> "Full name must be 100 characters or fewer"
        else -> null
      }

    val parsedAgeInt = trimmedAge.toIntOrNull()
    val ageError =
      when {
        trimmedAge.isEmpty() -> "Age is required"
        parsedAgeInt == null -> "Enter a valid whole number"
        parsedAgeInt < 0 || parsedAgeInt > 120 -> "Age must be between 0 and 120"
        else -> null
      }

    val phoneError =
      when {
        normalizedPhone.isEmpty() -> "Phone number is required"
        !PHONE_REGEX.matches(normalizedPhone) ->
          "Must be 10 digits starting with 07 or 01"
        else -> null
      }

    val genderError =
      if (Gender.entries.none { it.label == gender }) "Select Female or Male" else null

    val wardError =
      if (Ward.entries.none { it.label == ward }) "Select a valid ward" else null

    val isValid =
      patientIdError == null &&
        fullNameError == null &&
        ageError == null &&
        phoneError == null &&
        genderError == null &&
        wardError == null

    return PatientValidationResult(
      isValid = isValid,
      patientIdError = patientIdError,
      fullNameError = fullNameError,
      ageError = ageError,
      phoneError = phoneError,
      genderError = genderError,
      wardError = wardError,
      normalizedId = normalizedId,
      normalizedName = normalizedName,
      parsedAge = parsedAgeInt ?: 0,
      normalizedPhone = normalizedPhone,
    )
  }
}
