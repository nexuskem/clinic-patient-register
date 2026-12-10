# Afya Bora Clinic Patient Register — Lab Report

## 1. Interface Sketch

```text
+----------------------------------------------------+
| [+] Afya Bora                               [Out]  |
|     staff@clinic.org                               |
+----------------------------------------------------+
| Patient Details                           [Clear]  |
| +------------------------------------------------+ |
| | [Badge] Patient ID (P0001)              [Search] |
| +------------------------------------------------+ |
| +------------------------------------------------+ |
| | [Person] Full Name                             | |
| +------------------------------------------------+ |
| Gender                                             |
| [ (•) Female ]              [ ( ) Male ]           |
| +-------------------+ +--------------------------+ |
| | Age (0-120)       | | [Phone] Phone (07/01...) | |
| +-------------------+ +--------------------------+ |
| +------------------------------------------------+ |
| | [Hospital] Ward: Outpatient                [v] | |
| +------------------------------------------------+ |
| | Currently admitted                       (o  ) | |
| +------------------------------------------------+ |
| [ Register ] [ Search ] [ Update ] [ Delete ]      |
+----------------------------------------------------+
| Patients                      3 total • 1 admitted |
| +------------------------------------------------+ |
| | [Filter] Ward: All Wards                   [v] | |
| +------------------------------------------------+ |
| | Show admitted only                       (  o) | |
| +------------------------------------------------+ |
| +------------------------------------------------+ |
| | [P0001] Amina Wanjiku               [Admitted] | |
| | Female • 29 yrs  | Maternity    | 0712345678   | |
| +------------------------------------------------+ |
| +------------------------------------------------+ |
| | [P0002] Brian Kiprop              [Outpatient] | |
| | Male • 8 yrs     | Paediatrics  | 0112345678   | |
| +------------------------------------------------+ |
+----------------------------------------------------+
```

## 2. Test Table (T1–T10)

| ID | Test Case | Input / Action | Expected Result | Actual Result | Status |
| --- | --- | --- | --- | --- | --- |
| T1 | Register valid patient (`07` phone) | `P0001`, `Amina Wanjiku`, `Female`, `29`, `0712345678`, `Maternity`, `admitted=true` | Passes validation, creates document `patients/P0001` | Passes (`PatientValidatorTest.t1_validPatient_passesValidation`, `firestore.test.js`) | Pass |
| T2 | Duplicate patient ID refusal | Attempt to register `P0001` again | Refuses write without overwriting existing record; shows error | Passes (`PatientRepository.registerPatient` checks `existing.exists()`) | Pass |
| T3 | Invalid `patientId` format | `0001` or `P01` | Inline error on Patient ID; Firestore rules also reject | Passes (`PatientValidatorTest.t3_invalidPatientIdFormat_fails`, `firestore.test.js`) | Pass |
| T4 | Empty or short `fullName` | `""` or `"Al"` | Inline error requiring >= 3 characters; rules reject | Passes (`PatientValidatorTest.t4_shortOrEmptyFullName_fails`, `firestore.test.js`) | Pass |
| T5 | Age outside `0–120` | `-1` or `121` | Inline error requiring `0–120`; rules reject | Passes (`PatientValidatorTest.t5_ageOutOfRange_fails`, `firestore.test.js`) | Pass |
| T6 | Invalid phone prefix or length | `0812345678` or `071234567` | Inline error requiring 10 digits starting with `07` or `01`; rules reject | Passes (`PatientValidatorTest.t6_invalidPhonePrefixOrLength_fails`, `firestore.test.js`) | Pass |
| T7 | Valid `01` phone and boundary ages (`0`, `120`) | `P0042` age `0` phone `0112345678`; `P9999` age `120` | Accepted on client and Firestore rules | Passes (`PatientValidatorTest.t2_*`, `t8_*`) | Pass |
| T8 | Search by ID & Update patient | Search `P0001`, change phone to `0112345678`, ward to `Outpatient`, `admitted=false`, tap Update | Form populates from Firestore; `update()` modifies fields and preserves `createdAt` | Passes (`PatientRepository.getPatientById`, `updatePatient`, `firestore.test.js`) | Pass |
| T9 | Real-time list & Ward/Admitted filters | Add/update patient; select `Paediatrics` in ward filter; toggle `Show admitted only` | List updates automatically via snapshot listener; ward query uses `whereEqualTo("ward", ...)` | Passes (`PatientRepository.observePatients`, `firestore.test.js`) | Pass |
| T10 | Delete with confirmation dialog | Tap Delete on `P0001`, confirm in dialog | Confirmation dialog shown; confirming deletes `patients/P0001` | Passes (`PatientRegisterScreen` dialog + `PatientRepository.deletePatient`) | Pass |

## 3. Answers to Lab Report Questions

1. **Why does the model class (`Patient` / `Student`) need a public no-argument constructor and public getters and setters?**
   Cloud Firestore's Android SDK uses reflection (`DocumentSnapshot.toObject(Class<T>)`) to convert Firestore documents into Kotlin/Java objects. It first instantiates an empty object using the public no-argument constructor, then populates fields using matching public setter methods (or field/property access) and reads fields for serialization using public getters. Without a no-arg constructor and accessible properties/getters/setters, Firestore throws a `RuntimeException` during deserialization.

2. **Test T2 refused to add a duplicate record. What would have happened if `add` had called `set()` without reading the document first? Explain the difference between `set()` and `update()`.**
   Calling `document(id).set(data)` without checking whether the document already exists silently **overwrites** the entire existing document at that ID (wiping out previous details and `createdAt`).
   - `set(data)` creates a new document if the ID does not exist, or replaces the entire document if it already exists (unless `SetOptions.merge()` is passed).
   - `update(fields)` only modifies the specified fields on an **existing** document, preserves untouched fields, and fails with `NOT_FOUND` if the document does not exist.

3. **In test T9 the list updated without tapping any button. Explain the mechanism that made this happen.**
   The app attaches a real-time Firestore snapshot listener (`Query.snapshots()`, backed by `addSnapshotListener`) in `PatientRepository.observePatients(...)`. Whenever any document matching the query is added, modified, or deleted—whether locally or from another device—Cloud Firestore pushes the updated `QuerySnapshot` over the open stream to the listener, which emits the new list into the ViewModel's `StateFlow` and triggers Jetpack Compose to recompose the list automatically.

4. **Turn off the device's network, add a patient, then turn the network on again. Describe what happened and explain why.**
   While offline, adding the patient still succeeds immediately in the UI and appears in the live list because Cloud Firestore enables **offline persistence** by default on Android. The SDK writes the new document to its local on-device cache, fires local snapshot listeners right away (with estimated pending timestamps via `ServerTimestampBehavior.ESTIMATE`), and queues the write in a pending-writes queue. When the network turns back on, Firestore automatically reconnects and synchronizes the queued write to the Cloud Firestore backend.

5. **Explain the risk of leaving the database in test mode. Write a security rule for the `students` collection that allows writes only when `year` is a number from 1 to 6.**
   Leaving a Cloud Firestore database in test mode (`allow read, write: if true;`) allows anyone on the internet who discovers your project ID to read, overwrite, corrupt, or delete all clinic/student data and exhaust your read/write quota.

   Example security rule for the `students` collection requiring authentication and `year` between `1` and `6`:

   ```javascript
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /students/{studentId} {
         allow read: if request.auth != null;
         allow write: if request.auth != null &&
                         request.resource.data.year is int &&
                         request.resource.data.year >= 1 &&
                         request.resource.data.year <= 6;
       }
     }
   }
   ```

## 4. Screenshots Checklist for Submission

When taking screenshots from the running emulator alongside the Firebase Console (`gen-lang-client-0853983694` -> Firestore Database `ai-studio-android-afyabora-381e6472-4f19-46e4-ab89-5a2dea32141d` -> `patients`):
- **Create:** Form filled for `P0001` + `patients/P0001` document visible in Firestore Console.
- **Read / Search:** Searching `P0001` fills all fields + live list shows the patient card.
- **Update:** Updated phone/ward/admitted status reflected in both the app and the Firestore Console document.
- **Delete:** Confirmation dialog + document removed from both the app list and the Firestore Console.
