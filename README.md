# Afya Bora Health Centre - Clinic Patient Register

![Clinic Logo](app/src/main/res/drawable/ic_clinic_logo.svg) *(or medical cross vector)*

A real-time Android prototype application built in **Java** for **Afya Bora Health Centre** to digitize county health clinic patient registrations, replacing paper-based registers with a synchronized cloud database.

---

## 🏥 Scenario & Overview
At Afya Bora Health Centre, patient records were traditionally kept in paper registers leading to lost files and lack of visibility between reception desks and wards. This Android application allows reception and medical staff to:
- Register new patients with comprehensive validation.
- Search and view patient records instantly.
- Update patient phone numbers, wards, and admission status.
- Securely delete patient records with confirmation prompts.
- View real-time updates across multiple staff phones simultaneously via **Cloud Firestore**.

---

## 📱 Features & Architecture
- **Tech Stack**: 
  - Language: **Java** (Android SDK 24–37)
  - UI: **Android Jetpack**, **Material Components**, **RecyclerView**, **ConstraintLayout**
  - Backend/Database: **Google Cloud Firestore** (Real-time synchronization & offline caching)
- **CRUD Operations**: Complete Create, Read, Update, Delete workflow.
- **Robust Validation**:
  - Patient ID format (`P` followed by 4 digits, e.g., `P0001`).
  - Full Name (required, min 3 characters).
  - Gender selection (Female/Male RadioGroup).
  - Age (integer between 0 and 120).
  - Phone (10 digits starting with `07` or `01`).
  - Ward selection (Outpatient, Maternity, Paediatrics, Surgical).
  - Admission status (SwitchCompat).
- **Extension Features**:
  - Ward filter Spinner (`whereEqualTo("ward", ...)`).
  - "Show Admitted Only" switch filter.

---

## 🗄️ Firestore Data Schema
Collection: `patients` (Document ID = `patientId`)

| Field | Type | Validation / Format |
| :--- | :--- | :--- |
| `patientId` | String | Document ID, format `P` + 4 digits (e.g., `P0001`) |
| `fullName` | String | Required, $\ge$ 3 characters |
| `gender` | String | "Female" or "Male" |
| `age` | Number | Integer between 0 and 120 |
| `phone` | String | 10 digits starting with `07` or `01` |
| `ward` | String | "Outpatient", "Maternity", "Paediatrics", or "Surgical" |
| `admitted` | Boolean | `true` if currently admitted, `false` otherwise |

---

## 🔒 Security Rules
Example Firestore security rule restricting writes to valid age and non-empty names:
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /patients/{patientId} {
      allow read, write: if request.auth != null || 
        (request.resource.data.age >= 0 && 
         request.resource.data.age <= 120 && 
         request.resource.data.fullName is string && 
         request.resource.data.fullName.size() > 0);
    }
  }
}
```

---

## 🚀 Getting Started

1. **Clone the repository**:
   ```bash
   git clone https://github.com/YOUR_USERNAME/ClinicRegister.git
   ```
2. **Open in Android Studio**:
   - Open Android Studio and select **Open**, navigating to the cloned folder.
3. **Configure Firebase**:
   - Ensure your `google-services.json` file is placed in the `app/` directory (or configured in `strings.xml`).
4. **Build & Run**:
   - Sync project with Gradle files and run on an Android Emulator or physical device (Min SDK 24).

---

## 📄 Lab Report
A complete lab report containing interface sketches, test cases, and lab report questions is available in [.artifacts/lab_report.artifact.md](.artifacts/lab_report.artifact.md).
