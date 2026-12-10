package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.model.PatientValidator;
import org.junit.Test;

public class PatientValidatorTest {

  @Test
  public void validPatientWith07NumberPasses() {
    PatientValidator.ValidationResult result =
        PatientValidator.validate(
            " p0001 ", "Amina Wanjiku", "Female", "29", "0712345678", "Maternity");

    assertTrue(result.isValid);
    assertEquals("P0001", result.normalizedId);
    assertEquals("Amina Wanjiku", result.normalizedName);
    assertEquals(29, result.parsedAge);
    assertEquals("0712345678", result.normalizedPhone);
    assertNull(result.patientIdError);
    assertNull(result.fullNameError);
    assertNull(result.ageError);
    assertNull(result.phoneError);
    assertNull(result.genderError);
    assertNull(result.wardError);
  }

  @Test
  public void validPatientWith01NumberAndBoundaryAgesPasses() {
    PatientValidator.ValidationResult infant =
        PatientValidator.validate("P0042", "Baby Joy", "Female", "0", "0112345678", "Paediatrics");
    PatientValidator.ValidationResult elder =
        PatientValidator.validate(
            "P9999", "Mzee Juma", "Male", "120", "0198765432", "Outpatient");

    assertTrue(infant.isValid);
    assertEquals(0, infant.parsedAge);
    assertTrue(elder.isValid);
    assertEquals(120, elder.parsedAge);
  }

  @Test
  public void invalidPatientIdFormatFails() {
    assertNotNull(PatientValidator.validatePatientIdOnly("0001"));
    assertNotNull(PatientValidator.validatePatientIdOnly("P01"));
    assertNotNull(PatientValidator.validatePatientIdOnly(""));
    assertNull(PatientValidator.validatePatientIdOnly("P1234"));
  }

  @Test
  public void emptyOrShortFullNameFails() {
    PatientValidator.ValidationResult emptyResult =
        PatientValidator.validate("P0001", "", "Male", "30", "0712345678", "Outpatient");
    PatientValidator.ValidationResult shortResult =
        PatientValidator.validate("P0001", "Al", "Male", "30", "0712345678", "Outpatient");

    assertFalse(emptyResult.isValid);
    assertNotNull(emptyResult.fullNameError);
    assertFalse(shortResult.isValid);
    assertNotNull(shortResult.fullNameError);
  }

  @Test
  public void ageOutOfBoundsFails() {
    PatientValidator.ValidationResult negativeAge =
        PatientValidator.validate("P0002", "Brian Kiprop", "Male", "-1", "0712345678", "Surgical");
    PatientValidator.ValidationResult overAge =
        PatientValidator.validate(
            "P0002", "Brian Kiprop", "Male", "121", "0712345678", "Surgical");
    PatientValidator.ValidationResult nonNumeric =
        PatientValidator.validate(
            "P0002", "Brian Kiprop", "Male", "abc", "0712345678", "Surgical");

    assertFalse(negativeAge.isValid);
    assertNotNull(negativeAge.ageError);
    assertFalse(overAge.isValid);
    assertNotNull(overAge.ageError);
    assertFalse(nonNumeric.isValid);
    assertNotNull(nonNumeric.ageError);
  }

  @Test
  public void invalidPhoneNumberFails() {
    PatientValidator.ValidationResult wrongPrefix =
        PatientValidator.validate(
            "P0003", "Grace Njeri", "Female", "40", "0812345678", "Outpatient");
    PatientValidator.ValidationResult shortPhone =
        PatientValidator.validate(
            "P0003", "Grace Njeri", "Female", "40", "071234567", "Outpatient");

    assertFalse(wrongPrefix.isValid);
    assertNotNull(wrongPrefix.phoneError);
    assertFalse(shortPhone.isValid);
    assertNotNull(shortPhone.phoneError);
  }

  @Test
  public void invalidGenderOrWardFails() {
    PatientValidator.ValidationResult badGender =
        PatientValidator.validate(
            "P0004", "Peter Otieno", "Other", "35", "0712345678", "Outpatient");
    PatientValidator.ValidationResult badWard =
        PatientValidator.validate("P0004", "Peter Otieno", "Male", "35", "0712345678", "ICU");

    assertFalse(badGender.isValid);
    assertNotNull(badGender.genderError);
    assertFalse(badWard.isValid);
    assertNotNull(badWard.wardError);
  }
}
