package com.example.ui.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.auth.signOut

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientRegisterScreen(
  viewModel: PatientRegisterViewModel,
  staffDisplayName: String?,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val formState by viewModel.formState.collectAsStateWithLifecycle()
  val selectedWardFilter by viewModel.selectedWardFilter.collectAsStateWithLifecycle()
  val showAdmittedOnly by viewModel.showAdmittedOnly.collectAsStateWithLifecycle()
  val listState by viewModel.registerListState.collectAsStateWithLifecycle()

  val pendingDeleteId = formState.pendingDeletePatientId
  if (pendingDeleteId != null) {
    AlertDialog(
      onDismissRequest = viewModel::onDismissDeleteDialog,
      title = { Text(stringResource(R.string.delete_dialog_title)) },
      text = {
        Text(
          text = "Remove ${formState.pendingDeletePatientName ?: pendingDeleteId} ($pendingDeleteId)?"
        )
      },
      confirmButton = {
        TextButton(
          onClick = viewModel::onConfirmDelete,
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("confirm_delete_button"),
        ) {
          Text(stringResource(R.string.delete_dialog_confirm))
        }
      },
      dismissButton = {
        TextButton(
          onClick = viewModel::onDismissDeleteDialog,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("cancel_delete_button"),
        ) {
          Text(stringResource(R.string.delete_dialog_cancel))
        }
      },
      modifier = Modifier.testTag("delete_confirm_dialog"),
    )
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.LocalHospital,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(26.dp),
            )
            Column {
              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = staffDisplayName ?: stringResource(R.string.clinic_full_name),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        },
        actions = {
          IconButton(
            onClick = { signOut(credentialManager = credentialManager, scope = scope) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = stringResource(R.string.sign_out_desc),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
      )
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier.fillMaxSize().padding(innerPadding)
    ) {
      val isWideLayout = maxWidth >= 840.dp

      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxSize().padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          Column(
            modifier =
              Modifier.weight(0.48f).fillMaxHeight().verticalScroll(rememberScrollState())
          ) {
            PatientFormCard(
              state = formState,
              onPatientIdChanged = viewModel::onPatientIdChanged,
              onFullNameChanged = viewModel::onFullNameChanged,
              onGenderChanged = viewModel::onGenderChanged,
              onAgeChanged = viewModel::onAgeChanged,
              onPhoneChanged = viewModel::onPhoneChanged,
              onWardChanged = viewModel::onWardChanged,
              onAdmittedChanged = viewModel::onAdmittedChanged,
              onRegisterClicked = viewModel::onRegisterClicked,
              onSearchClicked = viewModel::onSearchClicked,
              onUpdateClicked = viewModel::onUpdateClicked,
              onDeleteClicked = viewModel::onRequestDeleteClicked,
              onClearClicked = viewModel::onClearForm,
              onDismissFeedback = viewModel::onDismissFeedback,
            )
          }

          LazyColumn(
            modifier = Modifier.weight(0.52f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            item(key = "filter_bar") {
              val counts = (listState as? UiState.Success)?.data
              RegisterFilterBar(
                selectedWardFilter = selectedWardFilter,
                showAdmittedOnly = showAdmittedOnly,
                totalCount = counts?.totalCount ?: 0,
                admittedCount = counts?.admittedCount ?: 0,
                onWardFilterSelected = viewModel::onWardFilterSelected,
                onShowAdmittedOnlyChanged = viewModel::onShowAdmittedOnlyChanged,
              )
            }
            when (val current = listState) {
              is UiState.Loading -> item(key = "loading") { RegisterLoadingCard() }
              is UiState.Error ->
                item(key = "error") {
                  RegisterErrorCard(
                    message = current.message,
                    onRetry = { viewModel.onWardFilterSelected(selectedWardFilter) },
                  )
                }
              is UiState.Success -> {
                if (current.data.patients.isEmpty()) {
                  item(key = "empty") { RegisterEmptyState() }
                } else {
                  items(items = current.data.patients, key = { it.patientId }) { patient ->
                    PatientCard(
                      patient = patient,
                      isSelected =
                        formState.patientId.trim().uppercase() == patient.patientId,
                      onClick = { viewModel.onSelectPatient(patient) },
                    )
                  }
                }
              }
            }
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          item(key = "patient_form") {
            PatientFormCard(
              state = formState,
              onPatientIdChanged = viewModel::onPatientIdChanged,
              onFullNameChanged = viewModel::onFullNameChanged,
              onGenderChanged = viewModel::onGenderChanged,
              onAgeChanged = viewModel::onAgeChanged,
              onPhoneChanged = viewModel::onPhoneChanged,
              onWardChanged = viewModel::onWardChanged,
              onAdmittedChanged = viewModel::onAdmittedChanged,
              onRegisterClicked = viewModel::onRegisterClicked,
              onSearchClicked = viewModel::onSearchClicked,
              onUpdateClicked = viewModel::onUpdateClicked,
              onDeleteClicked = viewModel::onRequestDeleteClicked,
              onClearClicked = viewModel::onClearForm,
              onDismissFeedback = viewModel::onDismissFeedback,
            )
          }

          item(key = "filter_bar") {
            val counts = (listState as? UiState.Success)?.data
            RegisterFilterBar(
              selectedWardFilter = selectedWardFilter,
              showAdmittedOnly = showAdmittedOnly,
              totalCount = counts?.totalCount ?: 0,
              admittedCount = counts?.admittedCount ?: 0,
              onWardFilterSelected = viewModel::onWardFilterSelected,
              onShowAdmittedOnlyChanged = viewModel::onShowAdmittedOnlyChanged,
            )
          }

          when (val current = listState) {
            is UiState.Loading -> item(key = "loading") { RegisterLoadingCard() }
            is UiState.Error ->
              item(key = "error") {
                RegisterErrorCard(
                  message = current.message,
                  onRetry = { viewModel.onWardFilterSelected(selectedWardFilter) },
                )
              }
            is UiState.Success -> {
              if (current.data.patients.isEmpty()) {
                item(key = "empty") { RegisterEmptyState() }
              } else {
                items(items = current.data.patients, key = { it.patientId }) { patient ->
                  PatientCard(
                    patient = patient,
                    isSelected =
                      formState.patientId.trim().uppercase() == patient.patientId,
                    onClick = { viewModel.onSelectPatient(patient) },
                  )
                }
              }
            }
          }

          item(key = "bottom_spacer") { Spacer(modifier = Modifier.width(1.dp)) }
        }
      }
    }
  }
}
