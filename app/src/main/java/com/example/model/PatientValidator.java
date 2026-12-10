package com.example.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class PatientValidator {

  public static final String ALL_WARDS = "All Wards";
  public static final List<String> WARDS =
      Arrays.asList("Outpatient", "Maternity", "Paediatrics", "Surgical");
  public static final List<String> WARD_FILTERS =
      Arrays.asList(ALL_WARDS, "Outpatient", "Maternity", "Paediatrics", "Surgical");
  public static final List<String> GENDERS = Arrays.asList("Female", "Male");

  private static final Pattern PATIENT_ID_PATTERN = Pattern.compile("^P\\d{4}$");
  private static final Pattern PHONE_PATTERN = Pattern.compile("^(07|01)\\d{8}$");

  private PatientValidator() {}

  public static final class ValidationResult {
    public final boolean isValid;
    public final String patientIdError;
    public final String fullNameError;
    public final String ageError;
    public final String phoneError;
    public final String genderError;
    public final String wardError;
    public final String normalizedId;
    public final String normalizedName;
    public final int parsedAge;
    public final String normalizedPhone;

    public ValidationResult(
        boolean isValid,
        String patientIdError,
        String fullNameError,
        String ageError,
        String phoneError,
        String genderError,
        String wardError,
        String normalizedId,
        String normalizedName,
        int parsedAge,
        String normalizedPhone) {
      this.isValid = isValid;
      this.patientIdError = patientIdError;
      this.fullNameError = fullNameError;
      this.ageError = ageError;
      this.phoneError = phoneError;
      this.genderError = genderError;
      this.wardError = wardError;
      this.normalizedId = normalizedId;
      this.normalizedName = normalizedName;
      this.parsedAge = parsedAge;
      this.normalizedPhone = normalizedPhone;
    }
  }

  public static String validatePatientIdOnly(String rawId) {
    String trimmed = rawId == null ? "" : rawId.trim().toUpperCase(Locale.ROOT);
    if (trimmed.isEmpty()) {
      return "Patient ID is required (e.g. P0001)";
    }
    if (!PATIENT_ID_PATTERN.matcher(trimmed).matches()) {
      return "Format must be P followed by 4 digits (e.g. P0001)";
    }
    return null;
  }

  public static ValidationResult validate(
      String patientId,
      String fullName,
      String gender,
      String ageInput,
      String phone,
      String ward) {

    String normalizedId = patientId == null ? "" : patientId.trim().toUpperCase(Locale.ROOT);
    String normalizedName = fullName == null ? "" : fullName.trim();
    String normalizedPhone = phone == null ? "" : phone.trim().replace(" ", "");
    String trimmedAge = ageInput == null ? "" : ageInput.trim();

    String patientIdError = validatePatientIdOnly(normalizedId);

    String fullNameError = null;
    if (normalizedName.isEmpty()) {
      fullNameError = "Full name is required";
    } else if (normalizedName.length() < 3) {
      fullNameError = "Full name must be at least 3 characters";
    } else if (normalizedName.length() > 100) {
      fullNameError = "Full name must be 100 characters or fewer";
    }

    int parsedAge = 0;
    String ageError = null;
    if (trimmedAge.isEmpty()) {
      ageError = "Age is required";
    } else {
      try {
        parsedAge = Integer.parseInt(trimmedAge);
        if (parsedAge < 0 || parsedAge > 120) {
          ageError = "Age must be between 0 and 120";
        }
      } catch (NumberFormatException e) {
        ageError = "Enter a valid whole number";
      }
    }

    String phoneError = null;
    if (normalizedPhone.isEmpty()) {
      phoneError = "Phone number is required";
    } else if (!PHONE_PATTERN.matcher(normalizedPhone).matches()) {
      phoneError = "Must be 10 digits starting with 07 or 01";
    }

    String genderError = GENDERS.contains(gender) ? null : "Select Female or Male";
    String wardError = WARDS.contains(ward) ? null : "Select a valid ward";

    boolean isValid =
        patientIdError == null
            && fullNameError == null
            && ageError == null
            && phoneError == null
            && genderError == null
            && wardError == null;

    return new ValidationResult(
        isValid,
        patientIdError,
        fullNameError,
        ageError,
        phoneError,
        genderError,
        wardError,
        normalizedId,
        normalizedName,
        parsedAge,
        normalizedPhone);
  }
}
