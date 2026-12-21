const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCountdown(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    shareCode: "GOAA-9104",
    title: "Goa Trip",
    targetEpochDay: 20850,
    category: "TRIPS",
    emoji: "✈️",
    repeatYearly: false,
    countUp: false,
    themeStyle: "WARM_SUNSET",
    overlayAlpha: 0.42,
    startEpochDay: 20750,
    sharedFriendNames: "Arjun,Zoe",
    pinned: true,
    archived: false,
    remindersEnabled: true,
    clientCreatedAtMillis: 1700000000000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validChecklistItem(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    countdownShareCode: "GOAA-9104",
    text: "Book return flights",
    done: false,
    clientCreatedAtMillis: 1700000000000,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any DaysTo data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("countdowns").get()
  );
  await assertFails(
    unauth
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("GOAA-9104")
      .set(validCountdown(ALICE_UID))
  );
});

test("Owner can create, update, list, and delete their profile, countdowns, and checklists", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Maya Patel",
      handle: "maya.p",
      bio: "Counting down to good days",
      defaultTheme: "SOFT_PASTEL",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      fullName: "Maya P.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("GOAA-9104")
      .set(validCountdown(ALICE_UID))
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("GOAA-9104")
      .update({
        title: "Goa Beach Trip",
        pinned: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("countdowns").get()
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("checklists")
      .doc("chk_1")
      .set(validChecklistItem(ALICE_UID))
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("checklists")
      .doc("chk_1")
      .update({
        done: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("checklists").get()
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("checklists")
      .doc("chk_1")
      .delete()
  );
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("GOAA-9104")
      .delete()
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).delete());
});

test("Cross-user access is strictly denied on profiles, countdowns, and checklists", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("countdowns")
      .doc("BOB-1001")
      .set(validCountdown(BOB_UID, { shareCode: "BOB-1001" }));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("checklists")
      .doc("bob_chk")
      .set(validChecklistItem(BOB_UID, { countdownShareCode: "BOB-1001" }));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).get());
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("countdowns").get()
  );
  await assertFails(
    alice
      .collection("users")
      .doc(BOB_UID)
      .collection("countdowns")
      .doc("BOB-1001")
      .update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    alice.collection("users").doc(BOB_UID).collection("checklists").get()
  );
});

test("Schema guards reject ghost keys, @DocumentId id key, future timestamps, and immutable field mutation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject ghost field on create
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("BAD-GHOST")
      .set(validCountdown(ALICE_UID, { shareCode: "BAD-GHOST", isAdmin: true }))
  );

  // Reject redundant @DocumentId `id` field
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("BAD-ID")
      .set(validCountdown(ALICE_UID, { shareCode: "BAD-ID", id: "BAD-ID" }))
  );

  // Reject future timestamp
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("BAD-TS")
      .set(
        validCountdown(ALICE_UID, {
          shareCode: "BAD-TS",
          createdAt: new Date(Date.now() + 60000),
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Valid create, then reject immutable createdAt mutation
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("OK-1001")
      .set(validCountdown(ALICE_UID, { shareCode: "OK-1001" }))
  );
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("OK-1001")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject oversized title
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("countdowns")
      .doc("OK-1001")
      .update({
        title: "A".repeat(121),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject empty users list
  await assertFails(alice.collection("users").get());
});
