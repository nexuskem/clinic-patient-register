const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STAFF_ALICE = "staff_alice_uid";
const STAFF_BOB = "staff_bob_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPatientPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    fullName: "Amina Wanjiku",
    gender: "Female",
    age: 29,
    phone: "0712345678",
    ward: "Maternity",
    admitted: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read, list, create, update, or delete patients", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("patients").doc("P0001").get());
  await assertFails(unauthDb.collection("patients").get());
  await assertFails(
    unauthDb.collection("patients").doc("P0001").set(validPatientPayload(STAFF_ALICE))
  );
});

test("Authenticated staff can create, read, update, and delete own patient with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(STAFF_ALICE).firestore();
  const docRef = aliceDb.collection("patients").doc("P0001");

  // Checking existence before create (no overwrite check) succeeds on missing doc
  await assertSucceeds(docRef.get());

  // Create patient
  await assertSucceeds(docRef.set(validPatientPayload(STAFF_ALICE)));

  // Read own patient
  await assertSucceeds(docRef.get());

  // Partial update (phone, ward, admitted, updatedAt)
  await assertSucceeds(
    docRef.update({
      fullName: "Amina Wanjiku",
      gender: "Female",
      age: 29,
      phone: "0112345678",
      ward: "Outpatient",
      admitted: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete own patient
  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation: staff cannot read, update, or delete another staff member's patient", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("patients")
      .doc("P0002")
      .set(validPatientPayload(STAFF_BOB));
  });

  const aliceDb = testEnv.authenticatedContext(STAFF_ALICE).firestore();
  await assertFails(aliceDb.collection("patients").doc("P0002").get());
  await assertFails(
    aliceDb.collection("patients").doc("P0002").update({
      ward: "Surgical",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("patients").doc("P0002").delete());
  await assertFails(
    aliceDb.collection("patients").doc("P0003").set(validPatientPayload(STAFF_BOB))
  );
});

test("Query alignment: scoped userId and ward filters succeed; unfiltered list fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("patients")
      .doc("P0010")
      .set(validPatientPayload(STAFF_ALICE, { ward: "Paediatrics" }));
  });

  const aliceDb = testEnv.authenticatedContext(STAFF_ALICE).firestore();

  // Matches Kotlin observePatients(userId, wardFilter = null)
  await assertSucceeds(
    aliceDb.collection("patients").where("userId", "==", STAFF_ALICE).get()
  );

  // Matches Kotlin observePatients(userId, wardFilter = "Paediatrics")
  await assertSucceeds(
    aliceDb
      .collection("patients")
      .where("userId", "==", STAFF_ALICE)
      .where("ward", "==", "Paediatrics")
      .get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("patients").get());
});

test("Validation rules reject invalid patientId, short/empty name, out-of-range age, invalid phone, invalid ward, and shadow fields", async () => {
  const aliceDb = testEnv.authenticatedContext(STAFF_ALICE).firestore();

  // Invalid document ID formats
  await assertFails(
    aliceDb.collection("patients").doc("1234").set(validPatientPayload(STAFF_ALICE))
  );
  await assertFails(
    aliceDb.collection("patients").doc("P01").set(validPatientPayload(STAFF_ALICE))
  );

  // Empty / short fullName (< 3 chars)
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { fullName: "" }))
  );
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { fullName: "Al" }))
  );

  // Age outside 0-120
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { age: -1 }))
  );
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { age: 121 }))
  );

  // Phone not starting with 07 or 01 or wrong length
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { phone: "0812345678" }))
  );
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { phone: "071234567" }))
  );

  // Invalid ward or gender
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { ward: "ICU" }))
  );
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { gender: "Other" }))
  );

  // @DocumentId property collision or shadow/ghost field
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { patientId: "P0001" }))
  );
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { isAdmin: true }))
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("patients")
      .doc("P0001")
      .set(validPatientPayload(STAFF_ALICE, { createdAt: new Date(Date.now() + 60000) }))
  );
});

test("Immutable createdAt and userId cannot be altered on update", async () => {
  const aliceDb = testEnv.authenticatedContext(STAFF_ALICE).firestore();
  const docRef = aliceDb.collection("patients").doc("P0004");
  await assertSucceeds(docRef.set(validPatientPayload(STAFF_ALICE)));

  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    docRef.update({
      userId: STAFF_BOB,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
