package com.example.ui.register

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PatientRepository
import com.example.model.Gender
import com.example.model.Patient
import com.example.model.PatientValidator
import com.example.model.Ward
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}

data class PatientFormState(
  val patientId: String = "",
  val fullName: String = "",
  val gender: String = Gender.FEMALE.label,
  val ageInput: String = "",
  val phone: String = "",
  val ward: String = Ward.OUTPATIENT.label,
  val admitted: Boolean = false,
  val patientIdError: String? = null,
  val fullNameError: String? = null,
  val ageError: String? = null,
  val phoneError: String? = null,
  val isSubmitting: Boolean = false,
  val feedbackMessage: String? = null,
  val isFeedbackError: Boolean = false,
  val pendingDeletePatientId: String? = null,
  val pendingDeletePatientName: String? = null,
)

data class RegisterListUiModel(
  val patients: List<Patient>,
  val totalCount: Int,
  val admittedCount: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PatientRegisterViewModel(
  private val repository: PatientRepository,
  private val currentUserId: String,
) : ViewModel() {

  private val _formState = MutableStateFlow(PatientFormState())
  val formState: StateFlow<PatientFormState> = _formState.asStateFlow()

  private val _selectedWardFilter = MutableStateFlow(Ward.ALL_WARDS_LABEL)
  val selectedWardFilter: StateFlow<String> = _selectedWardFilter.asStateFlow()

  private val _showAdmittedOnly = MutableStateFlow(false)
  val showAdmittedOnly: StateFlow<Boolean> = _showAdmittedOnly.asStateFlow()

  // Queries Firestore using whereEqualTo("userId", uid) and optional whereEqualTo("ward", selectedWard)
  private val rawPatientsState: StateFlow<UiState<List<Patient>>> =
    _selectedWardFilter
      .flatMapLatest { wardFilter ->
        val firestoreWard = if (wardFilter == Ward.ALL_WARDS_LABEL) null else wardFilter
        repository
          .observePatients(currentUserId, firestoreWard)
          .map<List<Patient>, UiState<List<Patient>>> { UiState.Success(it) }
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing patients", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync patient register"))
          }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val registerListState: StateFlow<UiState<RegisterListUiModel>> =
    combine(rawPatientsState, _showAdmittedOnly) { rawState, admittedOnly ->
        when (rawState) {
          is UiState.Loading -> UiState.Loading
          is UiState.Error -> rawState
          is UiState.Success -> {
            val allInWard = rawState.data
            val visible =
              if (admittedOnly) {
                allInWard.filter { it.admitted }
              } else {
                allInWard
              }
            UiState.Success(
              RegisterListUiModel(
                patients = visible,
                totalCount = allInWard.size,
                admittedCount = allInWard.count { it.admitted },
              )
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  fun onPatientIdChanged(value: String) {
    _formState.update {
      it.copy(
        patientId = value.uppercase().take(5),
        patientIdError = null,
        feedbackMessage = null,
      )
    }
  }

  fun onFullNameChanged(value: String) {
    _formState.update {
      it.copy(fullName = value, fullNameError = null, feedbackMessage = null)
    }
  }

  fun onGenderChanged(value: String) {
    _formState.update { it.copy(gender = value, feedbackMessage = null) }
  }

  fun onAgeChanged(value: String) {
    val digitsOnly = value.filter { ch -> ch.isDigit() }.take(3)
    _formState.update {
      it.copy(ageInput = digitsOnly, ageError = null, feedbackMessage = null)
    }
  }

  fun onPhoneChanged(value: String) {
    val digitsOnly = value.filter { ch -> ch.isDigit() }.take(10)
    _formState.update {
      it.copy(phone = digitsOnly, phoneError = null, feedbackMessage = null)
    }
  }

  fun onWardChanged(value: String) {
    _formState.update { it.copy(ward = value, feedbackMessage = null) }
  }

  fun onAdmittedChanged(value: Boolean) {
    _formState.update { it.copy(admitted = value, feedbackMessage = null) }
  }

  fun onWardFilterSelected(ward: String) {
    _selectedWardFilter.value = ward
  }

  fun onShowAdmittedOnlyChanged(enabled: Boolean) {
    _showAdmittedOnly.value = enabled
  }

  fun onSelectPatient(patient: Patient) {
    _formState.update {
      it.copy(
        patientId = patient.patientId,
        fullName = patient.fullName,
        gender = Gender.fromLabel(patient.gender).label,
        ageInput = patient.ageInt.toString(),
        phone = patient.phone,
        ward = Ward.fromLabel(patient.ward).label,
        admitted = patient.admitted,
        patientIdError = null,
        fullNameError = null,
        ageError = null,
        phoneError = null,
        feedbackMessage = null,
        isFeedbackError = false,
      )
    }
  }

  fun onClearForm() {
    _formState.value = PatientFormState()
  }

  fun onDismissFeedback() {
    _formState.update { it.copy(feedbackMessage = null) }
  }

  fun onRegisterClicked() {
    val state = _formState.value
    val validation =
      PatientValidator.validate(
        patientId = state.patientId,
        fullName = state.fullName,
        gender = state.gender,
        ageInput = state.ageInput,
        phone = state.phone,
        ward = state.ward,
      )

    if (!validation.isValid) {
      _formState.update {
        it.copy(
          patientIdError = validation.patientIdError,
          fullNameError = validation.fullNameError,
          ageError = validation.ageError,
          phoneError = validation.phoneError,
          feedbackMessage = "Check the highlighted fields.",
          isFeedbackError = true,
        )
      }
      return
    }

    viewModelScope.launch {
      _formState.update { it.copy(isSubmitting = true, feedbackMessage = null) }
      val result =
        repository.registerPatient(
          patientId = validation.normalizedId,
          fullName = validation.normalizedName,
          gender = state.gender,
          age = validation.parsedAge,
          phone = validation.normalizedPhone,
          ward = state.ward,
          admitted = state.admitted,
        )
      result.fold(
        onSuccess = {
          _formState.update {
            PatientFormState(
              feedbackMessage = "Registered ${validation.normalizedId}",
              isFeedbackError = false,
            )
          }
        },
        onFailure = { error ->
          _formState.update {
            it.copy(
              isSubmitting = false,
              feedbackMessage = error.localizedMessage ?: "Registration failed.",
              isFeedbackError = true,
            )
          }
        },
      )
    }
  }

  fun onSearchClicked() {
    val rawId = _formState.value.patientId
    val idError = PatientValidator.validatePatientIdOnly(rawId)
    if (idError != null) {
      _formState.update {
        it.copy(
          patientIdError = idError,
          feedbackMessage = null,
          isFeedbackError = true,
        )
      }
      return
    }

    val normalizedId = rawId.trim().uppercase()
    viewModelScope.launch {
      _formState.update { it.copy(isSubmitting = true, feedbackMessage = null) }
      val result = repository.getPatientById(currentUserId, normalizedId)
      result.fold(
        onSuccess = { patient ->
          if (patient == null) {
            _formState.update {
              it.copy(
                isSubmitting = false,
                patientId = normalizedId,
                feedbackMessage = "$normalizedId not found.",
                isFeedbackError = true,
              )
            }
          } else {
            _formState.update {
              it.copy(
                isSubmitting = false,
                patientId = patient.patientId,
                fullName = patient.fullName,
                gender = Gender.fromLabel(patient.gender).label,
                ageInput = patient.ageInt.toString(),
                phone = patient.phone,
                ward = Ward.fromLabel(patient.ward).label,
                admitted = patient.admitted,
                patientIdError = null,
                fullNameError = null,
                ageError = null,
                phoneError = null,
                feedbackMessage = null,
                isFeedbackError = false,
              )
            }
          }
        },
        onFailure = { error ->
          _formState.update {
            it.copy(
              isSubmitting = false,
              feedbackMessage = error.localizedMessage ?: "Search failed.",
              isFeedbackError = true,
            )
          }
        },
      )
    }
  }

  fun onUpdateClicked() {
    val state = _formState.value
    val validation =
      PatientValidator.validate(
        patientId = state.patientId,
        fullName = state.fullName,
        gender = state.gender,
        ageInput = state.ageInput,
        phone = state.phone,
        ward = state.ward,
      )

    if (!validation.isValid) {
      _formState.update {
        it.copy(
          patientIdError = validation.patientIdError,
          fullNameError = validation.fullNameError,
          ageError = validation.ageError,
          phoneError = validation.phoneError,
          feedbackMessage = "Check the highlighted fields.",
          isFeedbackError = true,
        )
      }
      return
    }

    viewModelScope.launch {
      _formState.update { it.copy(isSubmitting = true, feedbackMessage = null) }
      val result =
        repository.updatePatient(
          patientId = validation.normalizedId,
          fullName = validation.normalizedName,
          gender = state.gender,
          age = validation.parsedAge,
          phone = validation.normalizedPhone,
          ward = state.ward,
          admitted = state.admitted,
        )
      result.fold(
        onSuccess = {
          _formState.update {
            it.copy(
              isSubmitting = false,
              patientId = validation.normalizedId,
              fullName = validation.normalizedName,
              phone = validation.normalizedPhone,
              feedbackMessage = "Updated ${validation.normalizedId}",
              isFeedbackError = false,
            )
          }
        },
        onFailure = { error ->
          _formState.update {
            it.copy(
              isSubmitting = false,
              feedbackMessage = error.localizedMessage ?: "Update failed.",
              isFeedbackError = true,
            )
          }
        },
      )
    }
  }

  fun onRequestDeleteClicked() {
    val rawId = _formState.value.patientId
    val idError = PatientValidator.validatePatientIdOnly(rawId)
    if (idError != null) {
      _formState.update {
        it.copy(
          patientIdError = idError,
          feedbackMessage = null,
          isFeedbackError = true,
        )
      }
      return
    }
    val normalizedId = rawId.trim().uppercase()
    val name = _formState.value.fullName.trim().ifEmpty { normalizedId }
    _formState.update {
      it.copy(
        pendingDeletePatientId = normalizedId,
        pendingDeletePatientName = name,
      )
    }
  }

  fun onDismissDeleteDialog() {
    _formState.update {
      it.copy(pendingDeletePatientId = null, pendingDeletePatientName = null)
    }
  }

  fun onConfirmDelete() {
    val targetId = _formState.value.pendingDeletePatientId ?: return
    _formState.update {
      it.copy(
        pendingDeletePatientId = null,
        pendingDeletePatientName = null,
        isSubmitting = true,
        feedbackMessage = null,
      )
    }
    viewModelScope.launch {
      val result = repository.deletePatient(targetId)
      result.fold(
        onSuccess = {
          _formState.value =
            PatientFormState(
              feedbackMessage = "Removed $targetId",
              isFeedbackError = false,
            )
        },
        onFailure = { error ->
          _formState.update {
            it.copy(
              isSubmitting = false,
              feedbackMessage = error.localizedMessage ?: "Failed to delete patient.",
              isFeedbackError = true,
            )
          }
        },
      )
    }
  }

  private companion object {
    const val TAG = "PatientRegisterVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
