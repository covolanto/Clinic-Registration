package com.example.clinicregister;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private TextInputEditText etPatientId, etFullName, etAge, etPhone;
    private RadioGroup rgGender;
    private RadioButton rbFemale, rbMale;
    private Spinner spinnerWard, spinnerFilterWard;
    private SwitchCompat switchAdmitted, switchShowAdmittedOnly;
    private Button btnCreate, btnRead, btnUpdate, btnDelete;
    private RecyclerView recyclerViewPatients;
    private PatientAdapter patientAdapter;
    private List<Patient> patientList;

    private FirebaseFirestore db;
    private CollectionReference patientsRef;
    private ListenerRegistration listenerRegistration;

    private final String[] wards = {"Outpatient", "Maternity", "Paediatrics", "Surgical"};
    private final String[] filterWards = {"All Wards", "Outpatient", "Maternity", "Paediatrics", "Surgical"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize Firestore
        db = FirebaseFirestore.getInstance();
        patientsRef = db.collection("patients");

        // Initialize UI Views
        etPatientId = findViewById(R.id.etPatientId);
        etFullName = findViewById(R.id.etFullName);
        etAge = findViewById(R.id.etAge);
        etPhone = findViewById(R.id.etPhone);
        rgGender = findViewById(R.id.rgGender);
        rbFemale = findViewById(R.id.rbFemale);
        rbMale = findViewById(R.id.rbMale);
        spinnerWard = findViewById(R.id.spinnerWard);
        spinnerFilterWard = findViewById(R.id.spinnerFilterWard);
        switchAdmitted = findViewById(R.id.switchAdmitted);
        switchShowAdmittedOnly = findViewById(R.id.switchShowAdmittedOnly);
        btnCreate = findViewById(R.id.btnCreate);
        btnRead = findViewById(R.id.btnRead);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        recyclerViewPatients = findViewById(R.id.recyclerViewPatients);

        // Setup Spinners
        ArrayAdapter<String> wardAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, wards);
        wardAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerWard.setAdapter(wardAdapter);

        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, filterWards);
        filterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterWard.setAdapter(filterAdapter);

        // Setup RecyclerView
        patientList = new ArrayList<>();
        patientAdapter = new PatientAdapter(patientList, patient -> {
            // Fill form when a patient item is clicked in RecyclerView
            etPatientId.setText(patient.getPatientId());
            etFullName.setText(patient.getFullName());
            if ("Female".equals(patient.getGender())) {
                rbFemale.setChecked(true);
            } else if ("Male".equals(patient.getGender())) {
                rbMale.setChecked(true);
            }
            etAge.setText(String.valueOf(patient.getAge()));
            etPhone.setText(patient.getPhone());
            for (int i = 0; i < wards.length; i++) {
                if (wards[i].equals(patient.getWard())) {
                    spinnerWard.setSelection(i);
                    break;
                }
            }
            switchAdmitted.setChecked(patient.isAdmitted());
        });
        recyclerViewPatients.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewPatients.setAdapter(patientAdapter);

        // Button Listeners
        btnCreate.setOnClickListener(v -> createPatient());
        btnRead.setOnClickListener(v -> readPatient());
        btnUpdate.setOnClickListener(v -> updatePatient());
        btnDelete.setOnClickListener(v -> confirmDeletePatient());

        // Filter listeners
        spinnerFilterWard.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                setupRealtimeListener();
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        switchShowAdmittedOnly.setOnCheckedChangeListener((buttonView, isChecked) -> setupRealtimeListener());

        // Initial load
        setupRealtimeListener();
    }

    private boolean validateInputs(String patientId, String fullName, String ageStr, String phone) {
        // Patient ID: P followed by 4 digits
        if (!Pattern.matches("^P\\d{4}$", patientId)) {
            etPatientId.setError("Patient ID must be format P followed by 4 digits (e.g. P0001)");
            etPatientId.requestFocus();
            return false;
        }

        // Full Name: Required, at least 3 characters
        if (TextUtils.isEmpty(fullName) || fullName.trim().length() < 3) {
            etFullName.setError("Full name is required and must be at least 3 characters");
            etFullName.requestFocus();
            return false;
        }

        // Gender: RadioGroup
        if (rgGender.getCheckedRadioButtonId() == -1) {
            Toast.makeText(this, "Please select gender (Female or Male)", Toast.LENGTH_SHORT).show();
            return false;
        }

        // Age: 0 to 120
        if (TextUtils.isEmpty(ageStr)) {
            etAge.setError("Age is required");
            etAge.requestFocus();
            return false;
        }
        int age;
        try {
            age = Integer.parseInt(ageStr);
        } catch (NumberFormatException e) {
            etAge.setError("Invalid age number");
            etAge.requestFocus();
            return false;
        }
        if (age < 0 || age > 120) {
            etAge.setError("Age must be between 0 and 120");
            etAge.requestFocus();
            return false;
        }

        // Phone: 10 digits starting with 07 or 01
        if (!Pattern.matches("^(07|01)\\d{8}$", phone)) {
            etPhone.setError("Phone must be 10 digits starting with 07 or 01 (e.g. 0712345678)");
            etPhone.requestFocus();
            return false;
        }

        return true;
    }

    private void createPatient() {
        String patientId = etPatientId.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String ageStr = etAge.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        if (!validateInputs(patientId, fullName, ageStr, phone)) {
            return;
        }

        int selectedGenderId = rgGender.getCheckedRadioButtonId();
        RadioButton selectedGenderBtn = findViewById(selectedGenderId);
        String gender = selectedGenderBtn.getText().toString();
        int age = Integer.parseInt(ageStr);
        String ward = spinnerWard.getSelectedItem().toString();
        boolean admitted = switchAdmitted.isChecked();

        // Check if patient ID already exists (do not overwrite existing patient ID)
        patientsRef.document(patientId).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                etPatientId.setError("Patient ID already exists! Cannot overwrite existing record.");
                etPatientId.requestFocus();
                Toast.makeText(MainActivity.this, "Error: Patient ID already exists", Toast.LENGTH_SHORT).show();
            } else {
                Patient patient = new Patient(patientId, fullName, gender, age, phone, ward, admitted);
                patientsRef.document(patientId).set(patient)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(MainActivity.this, "Patient registered successfully", Toast.LENGTH_SHORT).show();
                            clearForm();
                        })
                        .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Failed to register: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Error checking ID: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void readPatient() {
        String patientId = etPatientId.getText().toString().trim();
        if (!Pattern.matches("^P\\d{4}$", patientId)) {
            etPatientId.setError("Enter a valid Patient ID to search (e.g. P0001)");
            etPatientId.requestFocus();
            return;
        }

        patientsRef.document(patientId).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                Patient patient = documentSnapshot.toObject(Patient.class);
                if (patient != null) {
                    etFullName.setText(patient.getFullName());
                    if ("Female".equals(patient.getGender())) {
                        rbFemale.setChecked(true);
                    } else if ("Male".equals(patient.getGender())) {
                        rbMale.setChecked(true);
                    }
                    etAge.setText(String.valueOf(patient.getAge()));
                    etPhone.setText(patient.getPhone());
                    for (int i = 0; i < wards.length; i++) {
                        if (wards[i].equals(patient.getWard())) {
                            spinnerWard.setSelection(i);
                            break;
                        }
                    }
                    switchAdmitted.setChecked(patient.isAdmitted());
                    Toast.makeText(MainActivity.this, "Patient record loaded", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(MainActivity.this, "Patient ID not found", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Search failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void updatePatient() {
        String patientId = etPatientId.getText().toString().trim();
        if (!Pattern.matches("^P\\d{4}$", patientId)) {
            etPatientId.setError("Enter a valid Patient ID to update");
            etPatientId.requestFocus();
            return;
        }

        String phone = etPhone.getText().toString().trim();
        if (!Pattern.matches("^(07|01)\\d{8}$", phone)) {
            etPhone.setError("Invalid phone format (10 digits starting with 07 or 01)");
            etPhone.requestFocus();
            return;
        }

        String ward = spinnerWard.getSelectedItem().toString();
        boolean admitted = switchAdmitted.isChecked();

        patientsRef.document(patientId).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                patientsRef.document(patientId)
                        .update("phone", phone, "ward", ward, "admitted", admitted)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(MainActivity.this, "Patient updated successfully", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            } else {
                Toast.makeText(MainActivity.this, "Patient ID does not exist. Cannot update.", Toast.LENGTH_SHORT).show();
            }
        }).addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void confirmDeletePatient() {
        String patientId = etPatientId.getText().toString().trim();
        if (!Pattern.matches("^P\\d{4}$", patientId)) {
            etPatientId.setError("Enter a valid Patient ID to delete");
            etPatientId.requestFocus();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Confirm Delete")
                .setMessage("Are you sure you want to delete patient " + patientId + "?")
                .setPositiveButton("Delete", (dialog, which) -> deletePatient(patientId))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deletePatient(String patientId) {
        patientsRef.document(patientId).delete()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Patient deleted successfully", Toast.LENGTH_SHORT).show();
                    clearForm();
                })
                .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void setupRealtimeListener() {
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }

        Query query = patientsRef;

        // Extension 1: Filter by Ward
        String selectedFilterWard = spinnerFilterWard.getSelectedItem() != null ? spinnerFilterWard.getSelectedItem().toString() : "All Wards";
        if (!"All Wards".equals(selectedFilterWard)) {
            query = query.whereEqualTo("ward", selectedFilterWard);
        }

        // Extension 2: Show Admitted Only
        if (switchShowAdmittedOnly.isChecked()) {
            query = query.whereEqualTo("admitted", true);
        }

        listenerRegistration = query.addSnapshotListener((value, error) -> {
            if (error != null) {
                Toast.makeText(MainActivity.this, "Listen failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }

            if (value != null) {
                patientList.clear();
                for (DocumentSnapshot doc : value.getDocuments()) {
                    Patient patient = doc.toObject(Patient.class);
                    if (patient != null) {
                        patientList.add(patient);
                    }
                }
                patientAdapter.notifyDataSetChanged();
            }
        });
    }

    private void clearForm() {
        etPatientId.setText("");
        etFullName.setText("");
        etAge.setText("");
        etPhone.setText("");
        rgGender.clearCheck();
        spinnerWard.setSelection(0);
        switchAdmitted.setChecked(false);
        etPatientId.requestFocus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}
