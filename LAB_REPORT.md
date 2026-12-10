# Lab Report: Clinic Patient Register (Afya Bora Health Centre)

**Student Name:** Obadiah Kemboi  
**Registration No.:** [Your Reg. No.]  
**Course / Unit:** [Course Code & Title]  
**Submission Date:** 8/12/2026  

---

## 1. Interface Sketch

Below is the layout sketch of the Afya Bora Clinic Patient Register screen, showing the registration form, CRUD action buttons, ward/admission filters, and real-time patient list.

```text
+----------------------------------------------------+
| Afya Bora Health Centre                  [Sign Out]|
+----------------------------------------------------+
| Patient Details                           [Clear]  |
| +------------------------------------------------+ |
| | Patient ID (e.g. P0001)                [Search]| |
| +------------------------------------------------+ |
| | Full Name                                      | |
| +------------------------------------------------+ |
| Gender:  (•) Female    ( ) Male                    |
| +-------------------+ +--------------------------+ |
| | Age (0–120)       | | Phone (07/01 + 8 digits) | |
| +-------------------+ +--------------------------+ |
| +------------------------------------------------+ |
| | Ward: [Outpatient                          v]  | |
| +------------------------------------------------+ |
| | Currently admitted                      (o  )  | |
| +------------------------------------------------+ |
|  [Register]   [Search]   [Update]   [Delete]       |
+----------------------------------------------------+
| Patients                        3 total, 1 admitted|
| Ward Filter: [All Wards                      v]    |
| Show admitted only                        (  o)    |
| +------------------------------------------------+ |
| | P0001  Amina Wanjiku                [Admitted] | |
| | Female, 29 yrs • Maternity • 0712345678        | |
| +------------------------------------------------+ |
| | P0002  Brian Kiprop               [Outpatient] | |
| | Male, 8 yrs • Paediatrics • 0112345678         | |
| +------------------------------------------------+ |
+----------------------------------------------------+
```

---

## 2. Application & CRUD Screenshots

### Staff Sign-In (Google Authentication)

| Session Check | Google Sign-In |
| --- | --- |
| ![Checking session](public/assets/aistudio/image_694b47fb.png) | ![Staff Sign-In](public/assets/aistudio/image_b36f1f05.png) |

### Read, Live Register & Ward View

![Live patient register showing P1243 and P2365](public/assets/aistudio/image_b458b8b5.png)

*Firestore Console view:* `[Insert matching Firestore Console screenshot]`

### Update Patient Record (`P1243`)

![Updated patient P1243 confirmation](public/assets/aistudio/image_afda8f3a.png)

*Firestore Console view:* `[Insert matching Firestore Console screenshot]`

### Create & Delete Operations

- **Create (Register):** `[Insert Create screenshot + Firestore Console screenshot]`
- **Delete (Confirmation Dialog & Removal):** `[Insert Delete confirmation screenshot + Firestore Console screenshot]`

---

## 3. Test Table

| Test | Scenario | Input / Action | Expected Outcome | Actual Outcome | Result |
| --- | --- | --- | --- | --- | --- |
| T1 | Register valid patient (`07` number) | `P0001`, `Amina Wanjiku`, `Female`, `29`, `0712345678`, `Maternity`, Admitted ON | Patient saved to `patients/P0001` and appears in list | Document created and shown in live list | Pass |
| T2 | Duplicate Patient ID | Enter `P0001` again and tap Register | Rejected without overwriting existing record | Error shown; existing record kept intact | Pass |
| T3 | Invalid Patient ID format | `0001` or `P01` | Inline error on Patient ID; write blocked | Inline validation error shown; rules reject | Pass |
| T4 | Empty or short Full Name | `""` or `Al` | Inline error requiring at least 3 characters | Validation error shown; rules reject | Pass |
| T5 | Age out of bounds | `-1` or `121` | Inline error requiring age between 0 and 120 | Validation error shown; rules reject | Pass |
| T6 | Invalid phone number | `0812345678` or `071234567` | Inline error requiring 10 digits starting with `07` or `01` | Validation error shown; rules reject | Pass |
| T7 | Valid `01` number and boundary ages | `P0042`, age `0`, phone `0112345678`; `P9999`, age `120` | Accepted and saved | Both boundary cases accepted | Pass |
| T8 | Search by ID and Update | Search `P0001`, change phone to `0112345678`, ward to `Outpatient`, Admitted OFF, tap Update | Form fills on Search; Update saves new values | Form populated and Firestore document updated | Pass |
| T9 | Real-time updates and filters | Select `Paediatrics` in ward filter; toggle Show admitted only | List updates automatically without refresh button | List filtered and synced in real time | Pass |
| T10 | Delete with confirmation | Select `P0001`, tap Delete, then confirm | Confirmation dialog appears; confirming removes record | Record deleted after confirmation | Pass |

---

## 4. Answers to Lab Report Questions

**1. Explain why the model class needs a public no-argument constructor and public getters and setters.**  
Cloud Firestore deserializes documents using reflection (`toObject()`). To convert a Firestore document back into an object, the SDK first creates an empty instance using the no-argument constructor and then fills in each field through its public setters or properties. Similarly, public getters are used when reading fields back out to serialize an object. Without a no-argument constructor and accessible getters/setters, Firestore cannot map the document and throws a runtime error.

**2. Test T2 refused to add a duplicate record. What would have happened if `add` had called `set()` without reading the document first? Explain the difference between `set()` and `update()`.**  
If `set()` had been called directly on `patients/P0001` without checking whether the document existed first, Firestore would have silently overwritten the existing patient record with the new data, erasing the original patient's details.  
- `set()` creates a document if it does not exist, or replaces the entire existing document if that ID is already taken.  
- `update()` only modifies the specific fields passed to it on an existing document (leaving other fields intact) and fails with a not-found error if the document does not exist.

**3. In test T9 the list updated without tapping any button. Explain the mechanism that made this happen.**  
The app uses a real-time Firestore snapshot listener (`addSnapshotListener` / `.snapshots()`). Rather than fetching data once, the listener keeps an active subscription to the `patients` query. Whenever a record is added, edited, or deleted in Firestore, the server pushes the updated snapshot to the app automatically, which refreshes the UI list right away.

**4. Turn off the emulator's network, add a patient, then turn the network on again. Describe what happened and explain why.**  
While offline, the new patient still saves locally and shows up immediately in the list. When the network is turned back on, the record syncs to Cloud Firestore automatically without needing to re-enter it. This happens because Firestore enables offline persistence by default on Android: writes go to the local cache first (triggering local listeners immediately) and wait in a pending queue until connectivity returns.

**5. Explain the risk of leaving the database in test mode. Write a security rule for the `students` collection that allows writes only when `year` is a number from 1 to 6.**  
Test mode (`allow read, write: if true;`) leaves the entire database open to anyone on the internet. Anyone who obtains the project ID can read private records, overwrite or wipe data, and run up unexpected read/write usage.

Security rule for `students` restricting writes to authenticated users where `year` is an integer from 1 to 6:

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
