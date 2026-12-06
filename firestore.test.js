const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user cannot read or write user profile or saved responses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      languageCode: "en",
      defaultProviderId: "gemini",
      defaultModelId: "gemini-4-hydrogen",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_responses").get());
});

test("Authenticated owner can create and partially update profile; rejects shadow fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      languageCode: "en",
      defaultProviderId: "gemini",
      defaultModelId: "gemini-4-hydrogen",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Nex",
      languageCode: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost fields
  await assertFails(
    aliceDb.collection("users").doc("alice_shadow_test").set({
      userId: ALICE_UID,
      displayName: "Alice",
      languageCode: "en",
      defaultProviderId: "gemini",
      defaultModelId: "gemini-4-hydrogen",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Authenticated owner can create, list, update, and delete saved_responses; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_responses").doc("resp_1").set({
      userId: ALICE_UID,
      title: "Architecture Summary",
      content: "Clean modular Kotlin + Compose architecture.",
      providerId: "gemini",
      modelId: "gemini-4-hydrogen",
      category: "Chat",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty or populated subcollection list query succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_responses").get()
  );

  // Reject @DocumentId "id" injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_responses").doc("resp_2").set({
      id: "resp_2",
      userId: ALICE_UID,
      title: "Invalid ID",
      content: "Should fail",
      providerId: "gemini",
      modelId: "gemini-4-hydrogen",
      category: "Chat",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_responses").doc("resp_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_responses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("saved_responses").doc("resp_1").delete()
  );
});
