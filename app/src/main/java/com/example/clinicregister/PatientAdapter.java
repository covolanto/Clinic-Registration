package com.example.clinicregister;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class PatientAdapter extends RecyclerView.Adapter<PatientAdapter.PatientViewHolder> {

    private List<Patient> patientList;
    private OnPatientClickListener listener;

    public interface OnPatientClickListener {
        void onPatientClick(Patient patient);
    }

    public PatientAdapter(List<Patient> patientList, OnPatientClickListener listener) {
        this.patientList = patientList;
        this.listener = listener;
    }

    public void setPatientList(List<Patient> patientList) {
        this.patientList = patientList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PatientViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_patient, parent, false);
        return new PatientViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PatientViewHolder holder, int position) {
        Patient patient = patientList.get(position);
        holder.tvPatientId.setText(patient.getPatientId());
        holder.tvFullName.setText(patient.getFullName());
        holder.tvGenderAge.setText(patient.getGender() + ", " + patient.getAge() + " yrs");
        holder.tvPhone.setText(patient.getPhone());
        holder.tvWard.setText("Ward: " + patient.getWard());

        if (patient.isAdmitted()) {
            holder.tvAdmittedStatus.setText("Admitted");
            holder.tvAdmittedStatus.setBackgroundColor(holder.itemView.getResources().getColor(android.R.color.holo_green_dark));
        } else {
            holder.tvAdmittedStatus.setText("Discharged");
            holder.tvAdmittedStatus.setBackgroundColor(holder.itemView.getResources().getColor(android.R.color.darker_gray));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPatientClick(patient);
            }
        });
    }

    @Override
    public int getItemCount() {
        return patientList.size();
    }

    public static class PatientViewHolder extends RecyclerView.ViewHolder {
        TextView tvPatientId, tvFullName, tvGenderAge, tvPhone, tvWard, tvAdmittedStatus;

        public PatientViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPatientId = itemView.findViewById(R.id.tvPatientId);
            tvFullName = itemView.findViewById(R.id.tvFullName);
            tvGenderAge = itemView.findViewById(R.id.tvGenderAge);
            tvPhone = itemView.findViewById(R.id.tvPhone);
            tvWard = itemView.findViewById(R.id.tvWard);
            tvAdmittedStatus = itemView.findViewById(R.id.tvAdmittedStatus);
        }
    }
}
