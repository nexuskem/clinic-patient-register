package com.example.ui.register

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Gender
import com.example.model.Ward
import com.example.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientFormCard(
  state: PatientFormState,
  onPatientIdChanged: (String) -> Unit,
  onFullNameChanged: (String) -> Unit,
  onGenderChanged: (String) -> Unit,
  onAgeChanged: (String) -> Unit,
  onPhoneChanged: (String) -> Unit,
  onWardChanged: (String) -> Unit,
  onAdmittedChanged: (Boolean) -> Unit,
  onRegisterClicked: () -> Unit,
  onSearchClicked: () -> Unit,
  onUpdateClicked: () -> Unit,
  onDeleteClicked: () -> Unit,
  onClearClicked: () -> Unit,
  onDismissFeedback: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var wardMenuExpanded by remember { mutableStateOf(false) }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.form_section_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
          onClick = onClearClicked,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("clear_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Clear,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(stringResource(R.string.action_clear))
        }
      }

      AnimatedVisibility(visible = state.feedbackMessage != null) {
        val isError = state.isFeedbackError
        Surface(
          color =
            if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.primaryContainer,
          shape = MaterialTheme.shapes.small,
          onClick = onDismissFeedback,
          modifier = Modifier.fillMaxWidth().testTag("form_feedback_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
              contentDescription = null,
              tint =
                if (isError) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = state.feedbackMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color =
                if (isError) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      OutlinedTextField(
        value = state.patientId,
        onValueChange = onPatientIdChanged,
        label = { Text(stringResource(R.string.label_patient_id)) },
        placeholder = { Text(stringResource(R.string.placeholder_patient_id)) },
        supportingText = state.patientIdError?.let { msg -> { Text(msg) } },
        isError = state.patientIdError != null,
        singleLine = true,
        textStyle = TextStyle(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
        leadingIcon = { Icon(imageVector = Icons.Filled.Badge, contentDescription = null) },
        trailingIcon = {
          IconButton(
            onClick = onSearchClicked,
            enabled = !state.isSubmitting,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("search_icon_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = stringResource(R.string.search_by_id_desc),
            )
          }
        },
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Next,
          ),
        modifier = Modifier.fillMaxWidth().testTag("patient_id_input"),
      )

      OutlinedTextField(
        value = state.fullName,
        onValueChange = onFullNameChanged,
        label = { Text(stringResource(R.string.label_full_name)) },
        placeholder = { Text(stringResource(R.string.placeholder_full_name)) },
        supportingText = state.fullNameError?.let { msg -> { Text(msg) } },
        isError = state.fullNameError != null,
        singleLine = true,
        leadingIcon = { Icon(imageVector = Icons.Filled.Person, contentDescription = null) },
        keyboardOptions =
          KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Next,
          ),
        modifier = Modifier.fillMaxWidth().testTag("full_name_input"),
      )

      // Gender RadioGroup
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = stringResource(R.string.label_gender),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().selectableGroup(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Gender.entries.forEach { option ->
            val selected = state.gender == option.label
            Surface(
              shape = MaterialTheme.shapes.small,
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              border =
                if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier =
                Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .selectable(
                    selected = selected,
                    onClick = { onGenderChanged(option.label) },
                    role = Role.RadioButton,
                  )
                  .testTag("gender_${option.label.lowercase()}_radio"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                RadioButton(selected = selected, onClick = null)
                Text(
                  text = option.label,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      // Age & Phone row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = state.ageInput,
          onValueChange = onAgeChanged,
          label = { Text(stringResource(R.string.label_age)) },
          placeholder = { Text(stringResource(R.string.placeholder_age)) },
          supportingText = state.ageError?.let { msg -> { Text(msg) } },
          isError = state.ageError != null,
          singleLine = true,
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
          modifier = Modifier.weight(0.38f).testTag("age_input"),
        )

        OutlinedTextField(
          value = state.phone,
          onValueChange = onPhoneChanged,
          label = { Text(stringResource(R.string.label_phone)) },
          placeholder = { Text(stringResource(R.string.placeholder_phone)) },
          supportingText = state.phoneError?.let { msg -> { Text(msg) } },
          isError = state.phoneError != null,
          singleLine = true,
          textStyle = TextStyle(fontFamily = MonoFontFamily),
          leadingIcon = { Icon(imageVector = Icons.Filled.Phone, contentDescription = null) },
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
          modifier = Modifier.weight(0.62f).testTag("phone_input"),
        )
      }

      // Ward Spinner (ExposedDropdownMenuBox)
      ExposedDropdownMenuBox(
        expanded = wardMenuExpanded,
        onExpandedChange = { wardMenuExpanded = it },
        modifier = Modifier.fillMaxWidth(),
      ) {
        OutlinedTextField(
          value = state.ward,
          onValueChange = {},
          readOnly = true,
          label = { Text(stringResource(R.string.label_ward)) },
          leadingIcon = {
            Icon(imageVector = Icons.Filled.LocalHospital, contentDescription = null)
          },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = wardMenuExpanded) },
          modifier =
            Modifier
              .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
              .fillMaxWidth()
              .testTag("ward_spinner"),
        )
        ExposedDropdownMenu(
          expanded = wardMenuExpanded,
          onDismissRequest = { wardMenuExpanded = false },
        ) {
          Ward.allLabels.forEach { wardOption ->
            DropdownMenuItem(
              text = { Text(wardOption) },
              onClick = {
                onWardChanged(wardOption)
                wardMenuExpanded = false
              },
              modifier = Modifier.testTag("ward_option_${wardOption.lowercase()}"),
            )
          }
        }
      }

      // Admitted Switch
      Surface(
        shape = MaterialTheme.shapes.medium,
        color =
          if (state.admitted) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.label_admitted),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Switch(
            checked = state.admitted,
            onCheckedChange = onAdmittedChanged,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("admitted_switch"),
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      // CRUD Action Buttons
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onRegisterClicked,
          enabled = !state.isSubmitting,
          modifier = Modifier.heightIn(min = 48.dp).testTag("register_button"),
        ) {
          if (state.isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_register))
        }

        OutlinedButton(
          onClick = onSearchClicked,
          enabled = !state.isSubmitting,
          modifier = Modifier.heightIn(min = 48.dp).testTag("search_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_search))
        }

        FilledTonalButton(
          onClick = onUpdateClicked,
          enabled = !state.isSubmitting,
          modifier = Modifier.heightIn(min = 48.dp).testTag("update_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Edit,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_update))
        }

        OutlinedButton(
          onClick = onDeleteClicked,
          enabled = !state.isSubmitting,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
          modifier = Modifier.heightIn(min = 48.dp).testTag("delete_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_delete))
        }
      }
    }
  }
}
