# Lab Report: Clinic Patient Register Android App (Afya Bora Health Centre)

## 1. Interface Sketch & Design

The user interface for the Clinic Patient Register app is designed using a clean, accessible layout (`ScrollView` containing Material Design TextInputLayouts, RadioGroup for gender selection, Spinner for ward selection, SwitchCompat for admission status, CRUD buttons, filter options, and a real-time updating RecyclerView).

```
+--------------------------------------------------+
|   Afya Bora Health Centre - Patient Register     |
+--------------------------------------------------+
| Patient ID: [ P0001                          ]   |
| Full Name:  [ Jane Doe                       ]   |
| Gender:     ( ) Female   (•) Male                |
| Age:        [ 32                             ]   |
| Phone:      [ 0712345678                     ]   |
| Ward:       [ Outpatient                   ▼ ]   |
| [✓] Currently Admitted                             |
|                                                  |
|  [ Register ]  [ Search ID ]                     |
|  [ Update   ]  [ Delete    ]                     |
|                                                  |
| Filter Ward: [ All Wards                     ▼ ]   |
| [ ] Show Admitted Only                           |
+--------------------------------------------------+
| Patient Register List (Real-time)                |
+--------------------------------------------------+
| P0001 | Jane Doe                   | [Admitted]  |
| Female, 32 yrs | 0712345678                      |
| Ward: Outpatient                                 |
+--------------------------------------------------+
| P0002 | John Smith                 | [Discharged]|
| Male, 45 yrs | 0112233445                        |
| Ward: Surgical                                   |
+--------------------------------------------------+
```

---

## 2. CRUD Operations & Firestore Console Mapping

- **Create**: Tapping **Register** validates all inputs (ID format `P\d{4}`, name $\ge$ 3 chars, age 0–120, phone 10 digits starting with `07`/`01`). It checks Firestore existence (`.get()`) to prevent overwriting existing patient IDs, then writes using `.set()`.
- **Read**: Tapping **Search ID** queries Firestore for the specific document ID and populates form fields. Tapping any item in the `RecyclerView` also auto-fills the form. Real-time updates use `.addSnapshotListener()`.
- **Update**: Tapping **Update** modifies existing patient records (phone number, ward, admission status) using `.update()`.
- **Delete**: Tapping **Delete** triggers a confirmation `AlertDialog` before removing the document via `.delete()`.

---

## 3. Test Table (Test Cases)

| Test ID | Test Case Description | Input Data | Expected Result | Actual Result | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **T1** | Valid Patient Registration | ID: `P0001`, Name: `Alice Wanjiku`, Gender: `Female`, Age: `28`, Phone: `0712345678`, Ward: `Maternity`, Admitted: `true` | Success message; record saved to Firestore and appears in RecyclerView. | Success message; saved and displayed in real-time. | **PASS** |
| **T2** | Duplicate Patient ID | ID: `P0001`, Name: `Different Person`, ... | Error displayed on `etPatientId` ("Patient ID already exists!"). Firestore record not overwritten. | Error shown; existing record preserved. | **PASS** |
| **T3** | Invalid Patient ID format | ID: `X123`, Name: `Bob`, Age: `40`, Phone: `0711223344` | ValidationError on `etPatientId` ("Must be format P followed by 4 digits"). | Error shown on field. | **PASS** |
| **T4** | Invalid Name (too short) | ID: `P0002`, Name: `Al`, Age: `25`, Phone: `0799887766` | ValidationError on `etFullName` ("Must be at least 3 characters"). | Error shown on field. | **PASS** |
| **T5** | Invalid Age (out of range) | ID: `P0003`, Name: `Charles`, Age: `135`, Phone: `0722334455` | ValidationError on `etAge` ("Must be between 0 and 120"). | Error shown on field. | **PASS** |
| **T6** | Invalid Phone number | ID: `P0004`, Name: `Diana`, Age: `35`, Phone: `0512345678` | ValidationError on `etPhone` ("Must start with 07 or 01 and be 10 digits"). | Error shown on field. | **PASS** |
| **T7** | Read / Search Patient by ID | Enter ID `P0001` and tap **Search ID** | Form fields populated with Alice Wanjiku's details. | Form populated successfully. | **PASS** |
| **T8** | Update Patient details | Change phone to `0799112233`, Ward to `Paediatrics`, tap **Update** | Success message; RecyclerView and Firestore reflect updated details. | Updated successfully in real-time. | **PASS** |
| **T9** | Real-time update sync | Add patient from another device/console | RecyclerView updates automatically without tapping refresh button. | List updated instantly via snapshot listener. | **PASS** |
| **T10** | Delete Patient with Confirmation | Select record `P0001`, tap **Delete**, confirm in dialog | Confirmation dialog appears; upon confirming, document is deleted and removed from list. | Deleted successfully. | **PASS** |

---

## 4. Lab Report Questions & Answers

### Q1: Explain why the Patient class needs a public no-argument constructor and public getters and setters.
- **No-argument constructor:** Required by Firebase Cloud Firestore when deserializing Firestore document snapshots back into Java objects (`snapshot.toObject(Patient.class)`). Without a default no-arg constructor, Firestore reflection cannot instantiate the object before setting property values.
- **Getters and Setters:** Firestore reflection accesses class properties via getters (during serialization/writing) and setters (during deserialization/reading). Public visibility ensures the Firestore library can read and write private fields securely and correctly.

### Q2: Test T2 refused to add a duplicate student/patient. What would have happened if addStudent() had called set() without reading the document first? Explain the difference between set() and update().
- **Without reading first:** Calling `set()` directly on an existing document ID overwrites the entire document with the new data, potentially wiping out existing fields if not using merge, or overwriting existing records unintentionally. By checking `.get()` first, we prevent accidental overwrites of existing patient records.
- **`set()` vs `update()`:**
  - `set()` creates a document if it does not exist, or completely replaces/overwrites an existing document with the provided data payload.
  - `update()` modifies specific fields on an existing document. If the document does not exist, `update()` fails with an error.

### Q3: In test T9 the list updated without tapping any button. Explain the mechanism that made this happen.
- The mechanism is Firebase Firestore's **real-time listeners** (`addSnapshotListener`). When data changes in Cloud Firestore (whether from the local app, another staff member's device, or the Firebase Console), Firestore pushes the updated query snapshot to the client app over an active persistent WebSocket/gRPC connection, triggering the event listener callback which updates the local list and notifies the `RecyclerView.Adapter`.

### Q4: Turn off the emulator’s network, add a patient, then turn the network on again. Describe what happened and explain why.
- **What happened:** When the network was off, the local write operation succeeded immediately in the local Firestore SDK cache (offline persistence enabled by default). The RecyclerView updated instantly. When the network was turned back on, Firestore automatically synchronized the offline mutation queue with the remote Cloud Firestore server in the cloud, syncing the new patient record to the backend.
- **Why:** Firestore client SDKs maintain a local persistent cache (LevelDB) supporting offline data access and automatic synchronization when network connectivity is restored.

### Q5: Explain the risk of leaving the database in test mode. Write a security rule for the collection that allows writes only when age is 0 to 120 and name is not empty.
- **Risk of test mode:** Leaving Cloud Firestore in test mode allows **any** client with your Firebase configuration to read and write data without authentication or authorization for 30 days, exposing sensitive patient medical data to unauthorized public access and data tampering.
- **Firestore Security Rules:**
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
*(For student collection as referenced in question variant: allowing writes only when year is a number from 1 to 6: `request.resource.data.year >= 1 && request.resource.data.year <= 6`).*
