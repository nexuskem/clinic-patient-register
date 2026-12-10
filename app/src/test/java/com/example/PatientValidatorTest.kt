package com.example

import com.example.model.PatientValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatientValidatorTest {
  @Test
  fun t1_validPatient_passesValidation() {
    val result =
      PatientValidator.validate(
        patientId = "p0001",
        fullName = "Amina Wanjiku",
        gender = "Female",
        ageInput = "29",
        phone = "0712345678",
        ward = "Maternity",
      )
    assertTrue(result.isValid)
    assertEquals("P0001", result.normalizedId)
    assertEquals("Amina Wanjiku", result.normalizedName)
    assertEquals(29, result.parsedAge)
    assertNull(result.patientIdError)
  }

  @Test
  fun t2_validPhoneStartingWith01_passesValidation() {
    val result =
      PatientValidator.validate(
        patientId = "P0042",
        fullName = "Brian Kiprop",
        gender = "Male",
        ageInput = "0",
        phone = "0112345678",
        ward = "Paediatrics",
      )
    assertTrue(result.isValid)
    assertEquals(0, result.parsedAge)
  }

  @Test
  fun t3_invalidPatientIdFormat_fails() {
    val result =
      PatientValidator.validate(
        patientId = "0001",
        fullName = "Amina Wanjiku",
        gender = "Female",
        ageInput = "29",
        phone = "0712345678",
        ward = "Outpatient",
      )
    assertFalse(result.isValid)
    assertNotNull(result.patientIdError)
  }

  @Test
  fun t4_shortOrEmptyFullName_fails() {
    val shortName =
      PatientValidator.validate(
        patientId = "P0002",
        fullName = "Al",
        gender = "Male",
        ageInput = "40",
        phone = "0712345678",
        ward = "Surgical",
      )
    assertFalse(shortName.isValid)
    assertNotNull(shortName.fullNameError)

    val emptyName =
      PatientValidator.validate(
        patientId = "P0002",
        fullName = "   ",
        gender = "Male",
        ageInput = "40",
        phone = "0712345678",
        ward = "Surgical",
      )
    assertFalse(emptyName.isValid)
    assertNotNull(emptyName.fullNameError)
  }

  @Test
  fun t5_ageOutOfRange_fails() {
    val tooOld =
      PatientValidator.validate(
        patientId = "P0003",
        fullName = "Grace Njeri",
        gender = "Female",
        ageInput = "121",
        phone = "0712345678",
        ward = "Outpatient",
      )
    assertFalse(tooOld.isValid)
    assertNotNull(tooOld.ageError)

    val negative =
      PatientValidator.validate(
        patientId = "P0003",
        fullName = "Grace Njeri",
        gender = "Female",
        ageInput = "-1",
        phone = "0712345678",
        ward = "Outpatient",
      )
    assertFalse(negative.isValid)
    assertNotNull(negative.ageError)
  }

  @Test
  fun t6_invalidPhonePrefixOrLength_fails() {
    val badPrefix =
      PatientValidator.validate(
        patientId = "P0004",
        fullName = "David Omondi",
        gender = "Male",
        ageInput = "34",
        phone = "0812345678",
        ward = "Surgical",
      )
    assertFalse(badPrefix.isValid)
    assertNotNull(badPrefix.phoneError)

    val shortPhone =
      PatientValidator.validate(
        patientId = "P0004",
        fullName = "David Omondi",
        gender = "Male",
        ageInput = "34",
        phone = "071234567",
        ward = "Surgical",
      )
    assertFalse(shortPhone.isValid)
    assertNotNull(shortPhone.phoneError)
  }

  @Test
  fun t7_invalidWardOrGender_fails() {
    val badWard =
      PatientValidator.validate(
        patientId = "P0005",
        fullName = "Mary Akinyi",
        gender = "Female",
        ageInput = "22",
        phone = "0722334455",
        ward = "ICU",
      )
    assertFalse(badWard.isValid)
    assertNotNull(badWard.wardError)

    val badGender =
      PatientValidator.validate(
        patientId = "P0005",
        fullName = "Mary Akinyi",
        gender = "Other",
        ageInput = "22",
        phone = "0722334455",
        ward = "Maternity",
      )
    assertFalse(badGender.isValid)
    assertNotNull(badGender.genderError)
  }

  @Test
  fun t8_ageBoundary120_passes() {
    val result =
      PatientValidator.validate(
        patientId = "P9999",
        fullName = "Mzee Juma",
        gender = "Male",
        ageInput = "120",
        phone = "0700000001",
        ward = "Outpatient",
      )
    assertTrue(result.isValid)
    assertEquals(120, result.parsedAge)
  }
}
