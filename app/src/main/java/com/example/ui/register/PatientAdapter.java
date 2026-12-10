package com.example.ui.register;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.R;
import com.example.model.Patient;
import com.google.android.material.card.MaterialCardView;
import java.util.ArrayList;
import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

  public interface OnPatientClickListener {
    void onPatientClick(Patient patient);
  }

  private final List<Patient> patients = new ArrayList<>();
  private final OnPatientClickListener clickListener;
  private String selectedPatientId = "";

  public PatientAdapter(OnPatientClickListener clickListener) {
    this.clickListener = clickListener;
  }

  public void submitList(List<Patient> newPatients) {
    patients.clear();
    if (newPatients != null) {
      patients.addAll(newPatients);
    }
    notifyDataSetChanged();
  }

  public void setSelectedPatientId(String patientId) {
    this.selectedPatientId = patientId != null ? patientId : "";
    notifyDataSetChanged();
  }

  @NonNull
  @Override
  public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
    View view =
        LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false);
    return new PatientViewHolder(view);
  }

  @Override
  public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
    Patient patient = patients.get(position);
    boolean isSelected = selectedPatientId.equalsIgnoreCase(patient.getPatientId());
    holder.bind(patient, isSelected, clickListener);
  }

  @Override
  public int getItemCount() {
    return patients.size();
  }

  public static class PatientViewHolder extends RecyclerView.ViewHolder {
    private final MaterialCardView cardPatient;
    private final TextView tvPatientId;
    private final TextView tvFullName;
    private final TextView tvAdmittedBadge;
    private final TextView tvGenderAge;
    private final TextView tvWard;
    private final TextView tvPhone;

    public PatientViewHolder(@NonNull View itemView) {
      super(itemView);
      cardPatient = itemView.findViewById(R.id.cardPatient);
      tvPatientId = itemView.findViewById(R.id.tvPatientId);
      tvFullName = itemView.findViewById(R.id.tvFullName);
      tvAdmittedBadge = itemView.findViewById(R.id.tvAdmittedBadge);
      tvGenderAge = itemView.findViewById(R.id.tvGenderAge);
      tvWard = itemView.findViewById(R.id.tvWard);
      tvPhone = itemView.findViewById(R.id.tvPhone);
    }

    public void bind(
        Patient patient, boolean isSelected, OnPatientClickListener clickListener) {
      Context context = itemView.getContext();

      tvPatientId.setText(patient.getPatientId());
      tvFullName.setText(patient.getFullName());
      tvGenderAge.setText(patient.getGender() + " \u2022 " + patient.getAge() + " yrs");
      tvWard.setText(patient.getWard());
      tvPhone.setText(patient.getPhone());

      if (patient.isAdmitted()) {
        tvAdmittedBadge.setText("Admitted");
        tvAdmittedBadge.setBackgroundResource(R.drawable.bg_admitted_badge);
        tvAdmittedBadge.setTextColor(
            ContextCompat.getColor(context, R.color.clinic_on_tertiary_container));
      } else {
        tvAdmittedBadge.setText("Outpatient");
        tvAdmittedBadge.setBackgroundResource(R.drawable.bg_status_badge);
        tvAdmittedBadge.setTextColor(
            ContextCompat.getColor(context, R.color.clinic_on_surface_variant));
      }

      if (isSelected) {
        cardPatient.setStrokeColor(ContextCompat.getColor(context, R.color.clinic_primary));
        cardPatient.setStrokeWidth(4);
      } else {
        cardPatient.setStrokeColor(
            ContextCompat.getColor(context, R.color.clinic_outline_variant));
        cardPatient.setStrokeWidth(2);
      }

      cardPatient.setOnClickListener(v -> clickListener.onPatientClick(patient));
    }
  }
}
