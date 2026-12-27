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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Minh",
    preferredLanguage: "en",
    showSecondarySubtitle: true,
    dailyGoalSessions: 2,
    hapticsEnabled: true,
    soundEnabled: false,
    preferredRoutineId: "gentle_awakening",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSession(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    routineId: "core_harmony",
    routineName: "Core Harmony",
    dateKey: "2026-12-26",
    completedReps: 10,
    durationSeconds: 130,
    squeezeSeconds: 4,
    holdSeconds: 4,
    relaxSeconds: 5,
    feeling: "relaxed",
    note: "Calm and steady breathing",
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

test("Unauthenticated users cannot read or write profiles or sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("s1").set(validSession(ALICE_UID))
  );
});

test("Owner can create, read, and partially update UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Partial update aligned with Kotlin UserProfileRepository.updatePreferences
  await assertSucceeds(
    profileRef.update({
      preferredLanguage: "vi",
      showSecondarySubtitle: false,
      dailyGoalSessions: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable field mutation (createdAt)
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject shadow/ghost field injection
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject invalid language enum
  await assertFails(
    profileRef.update({
      preferredLanguage: "fr",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject out-of-range goal
  await assertFails(
    profileRef.update({
      dailyGoalSessions: 25,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      dailyGoalSessions: 4,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation blocks reading or mutating another user's profile and sessions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("sessions").doc("bob_s1").set(validSession(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ preferredLanguage: "vi", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_s1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("sessions").doc("bob_s1").delete());
});

test("Owner can list empty sessions subcollection, create valid session, update note/feeling, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sessionsRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions");

  // Empty subcollection list must succeed without referencing resource.data
  await assertSucceeds(sessionsRef.get());

  // Create without note (optional omitted)
  const payloadNoNote = validSession(ALICE_UID);
  delete payloadNoNote.note;
  await assertSucceeds(sessionsRef.doc("sess_1").set(payloadNoNote));

  // Create with valid note
  await assertSucceeds(sessionsRef.doc("sess_2").set(validSession(ALICE_UID, { feeling: "strong" })));

  // Query aligned with Kotlin SessionRepository.observeSessions (orderBy createdAt desc)
  await assertSucceeds(sessionsRef.orderBy("createdAt", "desc").get());

  // Allowed partial update (feeling & note)
  await assertSucceeds(
    sessionsRef.doc("sess_1").update({
      feeling: "fatigued",
      note: "Took extra slow breaths",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable field edit on session (durationSeconds)
  await assertFails(
    sessionsRef.doc("sess_1").update({
      durationSeconds: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` key inside document body on create
  await assertFails(
    sessionsRef.doc("sess_bad_id").set({
      ...validSession(ALICE_UID),
      id: "sess_bad_id",
    })
  );

  // Reject invalid dateKey format
  await assertFails(
    sessionsRef.doc("sess_bad_date").set(validSession(ALICE_UID, { dateKey: "12/26/2026" }))
  );

  // Reject invalid feeling enum
  await assertFails(
    sessionsRef.doc("sess_bad_feeling").set(validSession(ALICE_UID, { feeling: "amazing" }))
  );

  // Reject oversized note (>300 chars)
  await assertFails(
    sessionsRef.doc("sess_big_note").set(validSession(ALICE_UID, { note: "a".repeat(301) }))
  );

  // Owner can delete own session
  await assertSucceeds(sessionsRef.doc("sess_1").delete());
});

test("Root-level unknown collections are denied by default", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("public_logs").get());
  await assertFails(aliceDb.collection("sessions").doc("x1").set(validSession(ALICE_UID)));
});
