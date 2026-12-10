package com.example;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.credentials.CredentialManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.data.PatientRepository;
import com.example.model.Patient;
import com.example.model.PatientValidator;
import com.example.model.PatientValidator.ValidationResult;
import com.example.ui.auth.GoogleSignInHelper;
import com.example.ui.register.PatientAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

  private FirebaseAuth auth;
  private CredentialManager credentialManager;
  private PatientRepository repository;
  private ListenerRegistration patientsListenerRegistration;
  private String activeUserId;

  // Auth views
  private View authContainer;
  private View registerContainer;
  private MaterialButton btnGoogleSignIn;
  private ProgressBar progressAuth;
  private TextView tvAuthError;

  // Register top bar & form views
  private TextView tvStaffName;
  private ImageButton btnSignOut;
  private TextView tvFeedback;
  private TextInputLayout tilPatientId;
  private TextInputEditText etPatientId;
  private TextInputLayout tilFullName;
  private TextInputEditText etFullName;
  private RadioGroup rgGender;
  private RadioButton rbFemale;
  private RadioButton rbMale;
  private TextInputLayout tilAge;
  private TextInputEditText etAge;
  private TextInputLayout tilPhone;
  private TextInputEditText etPhone;
  private Spinner spinnerWard;
  private SwitchMaterial switchAdmitted;
  private MaterialButton btnRegister;
  private MaterialButton btnSearch;
  private MaterialButton btnUpdate;
  private MaterialButton btnDelete;
  private MaterialButton btnClear;
  private ProgressBar progressForm;

  // List & filter views
  private TextView tvPatientCount;
  private Spinner spinnerWardFilter;
  private SwitchMaterial switchAdmittedOnly;
  private ProgressBar progressPatients;
  private TextView tvEmptyPatients;
  private RecyclerView rvPatients;
  private PatientAdapter patientAdapter;

  private final List<Patient> latestWardPatients = new ArrayList<>();
  private String currentWardFilter = PatientValidator.ALL_WARDS;

  private final FirebaseAuth.AuthStateListener authStateListener =
      new FirebaseAuth.AuthStateListener() {
        @Override
        public void onAuthStateChanged(@NonNull FirebaseAuth firebaseAuth) {
          FirebaseUser user = firebaseAuth.getCurrentUser();
          if (user == null) {
            stopListeningToPatients();
            activeUserId = null;
            showAuthScreen();
          } else {
            showRegisterScreen(user);
            if (!user.getUid().equals(activeUserId)) {
              activeUserId = user.getUid();
              startListeningToPatients(activeUserId, currentWardFilter);
            }
          }
        }
      };

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    EdgeToEdge.enable(this);
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_main);

    View root = findViewById(R.id.rootContainer);
    ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, windowInsets) -> {
          Insets insets =
              windowInsets.getInsets(
                  WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
          v.setPadding(insets.left, insets.top, insets.right, insets.bottom);
          return WindowInsetsCompat.CONSUMED;
        });

    auth = FirebaseAuth.getInstance();
    credentialManager = CredentialManager.create(this);
    repository = new PatientRepository(this);

    bindViews();
    setupSpinners();
    setupRecyclerView();
    setupListeners();

    if (auth.getCurrentUser() == null) {
      setAuthLoading(true, getString(R.string.checking_session));
      GoogleSignInHelper.attemptAutoSignIn(
          this,
          credentialManager,
          new GoogleSignInHelper.AuthCallback() {
            @Override
            public void onSuccess() {
              setAuthLoading(false, getString(R.string.sign_in_with_google));
            }

            @Override
            public void onCancelled() {
              setAuthLoading(false, getString(R.string.sign_in_with_google));
            }

            @Override
            public void onError(String message) {
              setAuthLoading(false, getString(R.string.sign_in_with_google));
              showAuthError(message);
            }
          });
    }
  }

  @Override
  protected void onStart() {
    super.onStart();
    auth.addAuthStateListener(authStateListener);
  }

  @Override
  protected void onStop() {
    super.onStop();
    auth.removeAuthStateListener(authStateListener);
  }

  @Override
  protected void onDestroy() {
    super.onDestroy();
    stopListeningToPatients();
  }

  private void bindViews() {
    authContainer = findViewById(R.id.authContainer);
    registerContainer = findViewById(R.id.registerContainer);
    btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
    progressAuth = findViewById(R.id.progressAuth);
    tvAuthError = findViewById(R.id.tvAuthError);

    tvStaffName = findViewById(R.id.tvStaffName);
    btnSignOut = findViewById(R.id.btnSignOut);
    tvFeedback = findViewById(R.id.tvFeedback);
    tilPatientId = findViewById(R.id.tilPatientId);
    etPatientId = findViewById(R.id.etPatientId);
    tilFullName = findViewById(R.id.tilFullName);
    etFullName = findViewById(R.id.etFullName);
    rgGender = findViewById(R.id.rgGender);
    rbFemale = findViewById(R.id.rbFemale);
    rbMale = findViewById(R.id.rbMale);
    tilAge = findViewById(R.id.tilAge);
    etAge = findViewById(R.id.etAge);
    tilPhone = findViewById(R.id.tilPhone);
    etPhone = findViewById(R.id.etPhone);
    spinnerWard = findViewById(R.id.spinnerWard);
    switchAdmitted = findViewById(R.id.switchAdmitted);
    btnRegister = findViewById(R.id.btnRegister);
    btnSearch = findViewById(R.id.btnSearch);
    btnUpdate = findViewById(R.id.btnUpdate);
    btnDelete = findViewById(R.id.btnDelete);
    btnClear = findViewById(R.id.btnClear);
    progressForm = findViewById(R.id.progressForm);

    tvPatientCount = findViewById(R.id.tvPatientCount);
    spinnerWardFilter = findViewById(R.id.spinnerWardFilter);
    switchAdmittedOnly = findViewById(R.id.switchAdmittedOnly);
    progressPatients = findViewById(R.id.progressPatients);
    tvEmptyPatients = findViewById(R.id.tvEmptyPatients);
    rvPatients = findViewById(R.id.rvPatients);
  }

  private void setupSpinners() {
    ArrayAdapter<String> wardAdapter =
        new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, PatientValidator.WARDS);
    wardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinnerWard.setAdapter(wardAdapter);

    ArrayAdapter<String> filterAdapter =
        new ArrayAdapter<>(
            this, android.R.layout.simple_spinner_item, PatientValidator.WARD_FILTERS);
    filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    spinnerWardFilter.setAdapter(filterAdapter);
  }

  private void setupRecyclerView() {
    patientAdapter =
        new PatientAdapter(
            patient -> {
              populateFormFromPatient(patient);
              clearErrorsAndFeedback();
            });
    rvPatients.setLayoutManager(new LinearLayoutManager(this));
    rvPatients.setAdapter(patientAdapter);
  }

  private void setupListeners() {
    btnGoogleSignIn.setOnClickListener(
        v -> {
          tvAuthError.setVisibility(View.GONE);
          setAuthLoading(true, getString(R.string.signing_in));
          GoogleSignInHelper.signInWithGoogle(
              this,
              credentialManager,
              new GoogleSignInHelper.AuthCallback() {
                @Override
                public void onSuccess() {
                  setAuthLoading(false, getString(R.string.sign_in_with_google));
                }

                @Override
                public void onCancelled() {
                  setAuthLoading(false, getString(R.string.sign_in_with_google));
                }

                @Override
                public void onError(String message) {
                  setAuthLoading(false, getString(R.string.sign_in_with_google));
                  showAuthError(message);
                }
              });
        });

    btnSignOut.setOnClickListener(
        v -> {
          stopListeningToPatients();
          activeUserId = null;
          GoogleSignInHelper.signOut(this, credentialManager, this::clearForm);
        });

    btnClear.setOnClickListener(
        v -> {
          clearForm();
          clearErrorsAndFeedback();
        });

    tilPatientId.setEndIconOnClickListener(v -> handleSearch());
    btnSearch.setOnClickListener(v -> handleSearch());
    btnRegister.setOnClickListener(v -> handleRegister());
    btnUpdate.setOnClickListener(v -> handleUpdate());
    btnDelete.setOnClickListener(v -> handleDeleteRequest());

    spinnerWardFilter.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          @Override
          public void onItemSelected(
              AdapterView<?> parent, View view, int position, long id) {
            String selected = parent.getItemAtPosition(position).toString();
            if (!selected.equals(currentWardFilter)) {
              currentWardFilter = selected;
              if (activeUserId != null) {
                startListeningToPatients(activeUserId, currentWardFilter);
              }
            }
          }

          @Override
          public void onNothingSelected(AdapterView<?> parent) {}
        });

    switchAdmittedOnly.setOnCheckedChangeListener((buttonView, isChecked) -> applyListFilters());
  }

  private void showAuthScreen() {
    authContainer.setVisibility(View.VISIBLE);
    registerContainer.setVisibility(View.GONE);
  }

  private void showRegisterScreen(FirebaseUser user) {
    authContainer.setVisibility(View.GONE);
    registerContainer.setVisibility(View.VISIBLE);
    String display = user.getDisplayName();
    if (display == null || display.trim().isEmpty()) {
      display = user.getEmail();
    }
    tvStaffName.setText(
        display != null && !display.trim().isEmpty()
            ? display
            : getString(R.string.clinic_full_name));
  }

  private void setAuthLoading(boolean loading, String buttonText) {
    btnGoogleSignIn.setEnabled(!loading);
    btnGoogleSignIn.setText(buttonText);
    progressAuth.setVisibility(loading ? View.VISIBLE : View.GONE);
  }

  private void showAuthError(String message) {
    tvAuthError.setText(message);
    tvAuthError.setVisibility(View.VISIBLE);
  }

  private void startListeningToPatients(String userId, String wardFilter) {
    stopListeningToPatients();
    progressPatients.setVisibility(View.VISIBLE);
    tvEmptyPatients.setVisibility(View.GONE);

    String queryWard = PatientValidator.ALL_WARDS.equals(wardFilter) ? null : wardFilter;
    patientsListenerRegistration =
        repository.observePatients(
            userId,
            queryWard,
            new PatientRepository.PatientsListener() {
              @Override
              public void onPatientsUpdated(List<Patient> patients) {
                progressPatients.setVisibility(View.GONE);
                latestWardPatients.clear();
                latestWardPatients.addAll(patients);
                applyListFilters();
              }

              @Override
              public void onError(String message) {
                progressPatients.setVisibility(View.GONE);
                showFeedback(message, true);
              }
            });
  }

  private void stopListeningToPatients() {
    if (patientsListenerRegistration != null) {
      patientsListenerRegistration.remove();
      patientsListenerRegistration = null;
    }
  }

  private void applyListFilters() {
    boolean admittedOnly = switchAdmittedOnly.isChecked();
    List<Patient> visible = new ArrayList<>();
    int admittedCount = 0;

    for (Patient p : latestWardPatients) {
      if (p.isAdmitted()) {
        admittedCount++;
      }
      if (!admittedOnly || p.isAdmitted()) {
        visible.add(p);
      }
    }

    tvPatientCount.setText(
        latestWardPatients.size() + " total \u2022 " + admittedCount + " admitted");
    patientAdapter.submitList(visible);

    if (visible.isEmpty()) {
      tvEmptyPatients.setVisibility(View.VISIBLE);
      rvPatients.setVisibility(View.GONE);
    } else {
      tvEmptyPatients.setVisibility(View.GONE);
      rvPatients.setVisibility(View.VISIBLE);
    }
  }

  private String getSelectedGender() {
    int checkedId = rgGender.getCheckedRadioButtonId();
    if (checkedId == R.id.rbMale) {
      return getString(R.string.gender_male);
    }
    return getString(R.string.gender_female);
  }

  private String getSelectedWard() {
    Object item = spinnerWard.getSelectedItem();
    return item != null ? item.toString() : PatientValidator.WARDS.get(0);
  }

  private ValidationResult validateFormInputs() {
    clearFieldErrors();
    String patientId = textOf(etPatientId);
    String fullName = textOf(etFullName);
    String gender = getSelectedGender();
    String ageInput = textOf(etAge);
    String phone = textOf(etPhone);
    String ward = getSelectedWard();

    ValidationResult result =
        PatientValidator.validate(patientId, fullName, gender, ageInput, phone, ward);

    if (!result.isValid) {
      if (result.patientIdError != null) tilPatientId.setError(result.patientIdError);
      if (result.fullNameError != null) tilFullName.setError(result.fullNameError);
      if (result.ageError != null) tilAge.setError(result.ageError);
      if (result.phoneError != null) tilPhone.setError(result.phoneError);
      showFeedback("Check the highlighted fields.", true);
    }
    return result;
  }

  private void handleRegister() {
    ValidationResult v = validateFormInputs();
    if (!v.isValid) return;

    String gender = getSelectedGender();
    String ward = getSelectedWard();
    boolean admitted = switchAdmitted.isChecked();

    setFormBusy(true);
    repository.registerPatient(
        v.normalizedId,
        v.normalizedName,
        gender,
        v.parsedAge,
        v.normalizedPhone,
        ward,
        admitted,
        new PatientRepository.ActionCallback() {
          @Override
          public void onSuccess() {
            setFormBusy(false);
            clearForm();
            showFeedback("Registered " + v.normalizedId, false);
          }

          @Override
          public void onError(String message) {
            setFormBusy(false);
            showFeedback(message, true);
          }
        });
  }

  private void handleSearch() {
    clearFieldErrors();
    tvFeedback.setVisibility(View.GONE);
    String rawId = textOf(etPatientId);
    String idError = PatientValidator.validatePatientIdOnly(rawId);
    if (idError != null) {
      tilPatientId.setError(idError);
      return;
    }
    if (activeUserId == null) return;

    String normalizedId = rawId.trim().toUpperCase(Locale.ROOT);
    setFormBusy(true);
    repository.getPatientById(
        activeUserId,
        normalizedId,
        new PatientRepository.PatientCallback() {
          @Override
          public void onSuccess(Patient patient) {
            setFormBusy(false);
            if (patient == null) {
              etPatientId.setText(normalizedId);
              showFeedback(normalizedId + " not found.", true);
            } else {
              populateFormFromPatient(patient);
            }
          }

          @Override
          public void onError(String message) {
            setFormBusy(false);
            showFeedback(message, true);
          }
        });
  }

  private void handleUpdate() {
    ValidationResult v = validateFormInputs();
    if (!v.isValid) return;

    String gender = getSelectedGender();
    String ward = getSelectedWard();
    boolean admitted = switchAdmitted.isChecked();

    setFormBusy(true);
    repository.updatePatient(
        v.normalizedId,
        v.normalizedName,
        gender,
        v.parsedAge,
        v.normalizedPhone,
        ward,
        admitted,
        new PatientRepository.ActionCallback() {
          @Override
          public void onSuccess() {
            setFormBusy(false);
            etPatientId.setText(v.normalizedId);
            etFullName.setText(v.normalizedName);
            etPhone.setText(v.normalizedPhone);
            patientAdapter.setSelectedPatientId(v.normalizedId);
            showFeedback("Updated " + v.normalizedId, false);
          }

          @Override
          public void onError(String message) {
            setFormBusy(false);
            showFeedback(message, true);
          }
        });
  }

  private void handleDeleteRequest() {
    clearFieldErrors();
    String rawId = textOf(etPatientId);
    String idError = PatientValidator.validatePatientIdOnly(rawId);
    if (idError != null) {
      tilPatientId.setError(idError);
      return;
    }

    String targetId = rawId.trim().toUpperCase(Locale.ROOT);
    String name = textOf(etFullName).trim();
    String label = name.isEmpty() ? targetId : name + " (" + targetId + ")";

    new MaterialAlertDialogBuilder(this)
        .setTitle(R.string.delete_dialog_title)
        .setMessage("Remove " + label + "?")
        .setNegativeButton(R.string.delete_dialog_cancel, null)
        .setPositiveButton(
            R.string.delete_dialog_confirm,
            (dialog, which) -> performDelete(targetId))
        .show();
  }

  private void performDelete(String targetId) {
    setFormBusy(true);
    repository.deletePatient(
        targetId,
        new PatientRepository.ActionCallback() {
          @Override
          public void onSuccess() {
            setFormBusy(false);
            clearForm();
            showFeedback("Removed " + targetId, false);
          }

          @Override
          public void onError(String message) {
            setFormBusy(false);
            showFeedback(message, true);
          }
        });
  }

  private void populateFormFromPatient(Patient patient) {
    etPatientId.setText(patient.getPatientId());
    etFullName.setText(patient.getFullName());
    if ("Male".equalsIgnoreCase(patient.getGender())) {
      rbMale.setChecked(true);
    } else {
      rbFemale.setChecked(true);
    }
    etAge.setText(String.valueOf(patient.getAge()));
    etPhone.setText(patient.getPhone());

    int wardIndex = PatientValidator.WARDS.indexOf(patient.getWard());
    spinnerWard.setSelection(Math.max(wardIndex, 0));
    switchAdmitted.setChecked(patient.isAdmitted());
    patientAdapter.setSelectedPatientId(patient.getPatientId());
  }

  private void clearForm() {
    etPatientId.setText("");
    etFullName.setText("");
    rbFemale.setChecked(true);
    etAge.setText("");
    etPhone.setText("");
    spinnerWard.setSelection(0);
    switchAdmitted.setChecked(false);
    patientAdapter.setSelectedPatientId("");
  }

  private void clearFieldErrors() {
    tilPatientId.setError(null);
    tilFullName.setError(null);
    tilAge.setError(null);
    tilPhone.setError(null);
  }

  private void clearErrorsAndFeedback() {
    clearFieldErrors();
    tvFeedback.setVisibility(View.GONE);
  }

  private void showFeedback(String message, boolean isError) {
    tvFeedback.setText(message);
    if (isError) {
      tvFeedback.setBackgroundColor(ContextCompat.getColor(this, R.color.clinic_error_container));
      tvFeedback.setTextColor(ContextCompat.getColor(this, R.color.clinic_on_error_container));
    } else {
      tvFeedback.setBackgroundColor(
          ContextCompat.getColor(this, R.color.clinic_primary_container));
      tvFeedback.setTextColor(
          ContextCompat.getColor(this, R.color.clinic_on_primary_container));
    }
    tvFeedback.setVisibility(View.VISIBLE);
  }

  private void setFormBusy(boolean busy) {
    progressForm.setVisibility(busy ? View.VISIBLE : View.GONE);
    btnRegister.setEnabled(!busy);
    btnSearch.setEnabled(!busy);
    btnUpdate.setEnabled(!busy);
    btnDelete.setEnabled(!busy);
  }

  private static String textOf(TextInputEditText editText) {
    return editText.getText() != null ? editText.getText().toString() : "";
  }
}
