# Afya Bora — Clinic Patient Register

An Android application built with Kotlin, Jetpack Compose (Material 3), and Cloud Firestore for **Afya Bora Health Centre** reception and ward staff to register patients, manage ward assignments, and track admissions in real time.

## Features

- **Staff Authentication:** Google Sign-In via Jetpack Credential Manager and Firebase Authentication.
- **Patient Registration (Create):** Validates every input field and checks document existence before writing so existing patient IDs are never overwritten.
- **Real-Time Register & Search (Read):** Displays live updates from Cloud Firestore via snapshot listeners, with search by Patient ID or tap-to-load from the list.
- **Patient Updates & Discharge (Update):** Updates patient details, phone numbers, ward transfers, and admission status while preserving creation metadata.
- **Confirmed Deletion (Delete):** Prompts for confirmation before removing a patient record.
- **Ward & Admission Filters:** Filter the live patient list by ward (`whereEqualTo("ward", ...)`) and toggle **Show admitted only**.
- **Adaptive Layout:** Single-column scrollable layout on phones and side-by-side form and register panes on tablets (`>= 840dp`).

## Data Model & Validation Rules

Each patient is stored in the `patients` collection in Cloud Firestore using `patientId` as the document ID. Both client-side validation (`PatientValidator`) and `firestore.rules` enforce the following constraints:

| Field | Type | Widget | Validation Rule |
| --- | --- | --- | --- |
| `patientId` | `String` | Text field | Document ID, `P` followed by 4 digits (e.g. `P0001`) |
| `fullName` | `String` | Text field | Required, 3 to 100 characters |
| `gender` | `String` | Radio buttons | `Female` or `Male` |
| `age` | `Int` | Number field | Whole number from `0` to `120` |
| `phone` | `String` | Phone field | 10 digits starting with `07` or `01` |
| `ward` | `String` | Dropdown | `Outpatient`, `Maternity`, `Paediatrics`, or `Surgical` |
| `admitted` | `Boolean` | Switch | `true` if currently admitted |

## Project Structure

- `app/src/main/java/com/example/MainActivity.kt` — Entry point and auth-gated root navigation.
- `app/src/main/java/com/example/model/Patient.kt` — `Patient` Firestore data model, `Gender`/`Ward` enums, and `PatientValidator`.
- `app/src/main/java/com/example/data/PatientRepository.kt` — Cloud Firestore real-time queries and CRUD operations.
- `app/src/main/java/com/example/data/FirestoreErrorHandler.kt` — Structured Firestore error logging.
- `app/src/main/java/com/example/ui/auth/` — Credential Manager Google Sign-In flow and `AuthScreen`.
- `app/src/main/java/com/example/ui/register/` — `PatientRegisterViewModel`, `PatientFormCard`, `PatientListComponents`, and `PatientRegisterScreen`.
- `app/src/main/java/com/example/ui/theme/` — Material 3 theme, color palette, and bundled typography (`Plus Jakarta Sans`, `Inter`, `JetBrains Mono`).
- `firestore.rules` & `firebase-blueprint.json` — Firestore security rules and schema blueprint.
- `firestore.test.js` — Security rules unit tests (`@firebase/rules-unit-testing`).
- `app/src/test/java/com/example/PatientValidatorTest.kt` — Unit tests for patient validation rules.

## Verification & Testing

### Android Build & Unit Tests

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests "com.example.PatientValidatorTest"
```

### Firestore Security Rules Tests

Start the Cloud Firestore emulator (configured on port `8085` in `firebase.json`) and run:

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
