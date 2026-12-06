const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_skyhop_123";
const BOB_UID = "bob_skyhop_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function buildValidProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Oyuncu Bir",
    totalScore: 0,
    totalStars: 0,
    highestUnlockedLevel: 1,
    soundEnabled: true,
    createdAt: now,
    updatedAt: now,
  };
}

function buildValidProgress(uid, levelNumber) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    levelNumber,
    starsEarned: 3,
    bestScore: 450,
    bestTimeMs: 18400,
    completedCount: 1,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("level_progress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_1").set(
      buildValidProgress(ALICE_UID, 1)
    )
  );
});

test("Owner profile: valid create and allowed partial updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(buildValidProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Toggle soundEnabled
  await assertSucceeds(
    profileRef.update({
      soundEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Update progression totals
  await assertSucceeds(
    profileRef.update({
      totalScore: 1250,
      totalStars: 6,
      highestUnlockedLevel: 3,
      displayName: "SkyRunner",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Owner profile: rejects ghost fields, immutable mutation, future timestamps, and out-of-range bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject ghost field
  await assertFails(
    profileRef.set({
      ...buildValidProfile(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.set({
      ...buildValidProfile(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid profile first
  await assertSucceeds(profileRef.set(buildValidProfile(ALICE_UID)));

  // Reject createdAt overwrite
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject out-of-range totalStars (> 30)
  await assertFails(
    profileRef.update({
      totalScore: 500,
      totalStars: 31,
      highestUnlockedLevel: 2,
      displayName: "Oyuncu Bir",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Level progress: owner create, list, and partial update succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const progressCol = aliceDb.collection("users").doc(ALICE_UID).collection("level_progress");

  // Empty list query must succeed for owner
  await assertSucceeds(progressCol.get());

  const level1Ref = progressCol.doc("level_1");
  await assertSucceeds(level1Ref.set(buildValidProgress(ALICE_UID, 1)));

  // Non-empty list query matches Kotlin repository
  await assertSucceeds(progressCol.get());

  // Partial update on mutable score/stars fields
  await assertSucceeds(
    level1Ref.update({
      starsEarned: 3,
      bestScore: 520,
      bestTimeMs: 15200,
      completedCount: 2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject mutating immutable levelNumber
  await assertFails(
    level1Ref.update({
      levelNumber: 2,
      starsEarned: 3,
      bestScore: 520,
      bestTimeMs: 15200,
      completedCount: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject @DocumentId "id" key in create payload
  await assertFails(
    progressCol.doc("level_2").set({
      id: "level_2",
      ...buildValidProgress(ALICE_UID, 2),
    })
  );

  // Reject invalid starsEarned (> 3)
  await assertFails(
    progressCol.doc("level_2").set({
      ...buildValidProgress(ALICE_UID, 2),
      starsEarned: 4,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_1").set(
      buildValidProgress(ALICE_UID, 1)
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      soundEnabled: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("level_progress").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_1").update({
      starsEarned: 1,
      bestScore: 100,
      bestTimeMs: 99999,
      completedCount: 1,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_2").set(
      buildValidProgress(ALICE_UID, 2)
    )
  );
});
