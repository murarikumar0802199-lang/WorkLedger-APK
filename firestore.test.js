const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/attendance`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/attendance/2026-04-10`).set({
      userId: ALICE_UID,
      date: "2026-04-10",
      leaveType: "VACATION",
      leaveDuration: "FULL",
      holiday: "NONE",
      overtimeHours: 0,
      tardyMinutes: 0,
      workplace: "OFFICE",
      note: "",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/finance`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/lending`).get());
});

test("Owner can create, partially update, list, and delete attendance records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/attendance/2026-04-15`);

  await assertSucceeds(
    ref.set({
      userId: ALICE_UID,
      date: "2026-04-15",
      leaveType: "VACATION",
      leaveDuration: "HALF",
      holiday: "NONE",
      overtimeHours: 2.5,
      tardyMinutes: 10,
      workplace: "HOME",
      note: "Half day morning leave",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    ref.update({
      overtimeHours: 5.0,
      note: "Extended shift",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/attendance`).get());

  // Reject ghost field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/attendance/2026-04-16`).set({
      id: "2026-04-16",
      userId: ALICE_UID,
      date: "2026-04-16",
      leaveType: "NONE",
      leaveDuration: "FULL",
      holiday: "NONE",
      overtimeHours: 0,
      tardyMinutes: 0,
      workplace: "NONE",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid future timestamp
  await assertFails(
    ref.update({
      note: "Tampered",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly blocked across attendance, finance, and lending", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`users/${BOB_UID}/attendance/2026-04-01`).set({
      userId: BOB_UID,
      date: "2026-04-01",
      leaveType: "SICK",
      leaveDuration: "FULL",
      holiday: "NONE",
      overtimeHours: 0,
      tardyMinutes: 0,
      workplace: "NONE",
      note: "Private note",
      createdAt: past,
      updatedAt: past,
    });
    await db.doc(`users/${BOB_UID}/finance/fin_1`).set({
      userId: BOB_UID,
      date: "2026-04-01",
      type: "INCOME",
      category: "Salary",
      amount: 50000,
      note: "Monthly salary",
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/attendance/2026-04-01`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/attendance`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/finance/fin_1`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/finance/fin_1`).update({
      amount: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Finance and Lending valid payloads succeed and invalid bounds fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/finance/fin_100`).set({
      userId: ALICE_UID,
      date: "2026-04-12",
      type: "EXPENSE",
      category: "Food",
      amount: 350.5,
      note: "Lunch",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative or zero amount
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/finance/fin_bad`).set({
      userId: ALICE_UID,
      date: "2026-04-12",
      type: "EXPENSE",
      category: "Food",
      amount: 0,
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/lending/lend_1`).set({
      userId: ALICE_UID,
      date: "2026-04-12",
      direction: "LENT",
      personName: "Rahul",
      amount: 2000,
      dueDate: "2026-05-01",
      note: "Travel advance",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/lending/lend_1`).update({
      status: "SETTLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Empty dueDate allowed
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/lending/lend_2`).set({
      userId: ALICE_UID,
      date: "2026-04-13",
      direction: "BORROWED",
      personName: "Amit",
      amount: 500,
      dueDate: "",
      note: "Fuel",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Settings doc
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/profile/settings`).set({
      userId: ALICE_UID,
      currencyCode: "INR",
      currencySymbol: "₹",
      defaultWorkHoursPerDay: 8,
      createdAt: created,
      updatedAt: created,
    })
  );
});
