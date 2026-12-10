# Afya Bora

Clinic patient register app for Afya Bora Health Centre, built with Kotlin, Jetpack Compose, and Cloud Firestore.

## What it does

Reception and ward staff sign in with Google to manage the clinic's patient register in real time:

- Register patients (`P0001` format) without overwriting existing IDs
- Look up a patient by ID or tap someone in the list to load their details
- Update phone numbers, ward assignments, and admission status
- Remove records after a confirmation prompt
- Filter the live list by ward (`Outpatient`, `Maternity`, `Paediatrics`, `Surgical`) or admitted patients only

## Screenshots

| Sign-In | Patient Form (Update) | Patient Register |
| --- | --- | --- |
| ![Staff Sign-In](public/assets/aistudio/image_b36f1f05.png) | ![Updated Patient](public/assets/aistudio/image_afda8f3a.png) | ![Patient Register](public/assets/aistudio/image_b458b8b5.png) |

## Patient fields & rules

Documents live in the `patients` collection using `patientId` as the document ID. Client validation (`PatientValidator`) and `firestore.rules` both enforce:

- `patientId`: `P` followed by 4 digits (e.g. `P0001`)
- `fullName`: 3–100 characters
- `gender`: `Female` or `Male`
- `age`: `0` to `120`
- `phone`: 10 digits starting with `07` or `01`
- `ward`: `Outpatient`, `Maternity`, `Paediatrics`, or `Surgical`
- `admitted`: `true` or `false`

## Where things live

- `app/src/main/java/com/example/MainActivity.kt` — entry point and Google Sign-In gate
- `app/src/main/java/com/example/model/Patient.kt` — data model and `PatientValidator`
- `app/src/main/java/com/example/data/PatientRepository.kt` — Firestore listeners and CRUD calls
- `app/src/main/java/com/example/ui/auth/` — Credential Manager sign-in flow
- `app/src/main/java/com/example/ui/register/` — registration form, filters, and patient list
- `firestore.rules` & `firestore.test.js` — security rules and emulator tests
- `LAB_REPORT.md` — interface sketch, test table, and lab report question answers

## Running checks

Compile and run the validation unit tests:

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests "com.example.PatientValidatorTest"
```

Run the Firestore security rules tests against the local emulator (port `8085` in `firebase.json`):

```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
