const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DB_ID = "ai-studio-android-hoodflow-cc4d9bc6-b4ef-4e48-a2b1-4dc17002aec0";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_emsteel";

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

test("Unauthenticated user cannot read or write user profiles, projects, or assigned_users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("p1").get());
  await assertFails(unauthDb.collection("assigned_users").doc("eng@example.com").get());
});

test("Owner can create, read, update, and list own projects; cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore(DB_ID);
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore(DB_ID);

  const now = new Date(Date.now() - 2000);
  const projectPayload = {
    projectId: "proj_1",
    ownerUid: ALICE_UID,
    ownerEmail: "alice@example.com",
    projectName: "Hotel Main Kitchen",
    clientName: "Apex Hospitality",
    facilitySector: "COMMERCIAL_KITCHEN",
    countryCode: "GCC",
    experienceMode: "CONSULTANT",
    snapshotJson: "{\"projectName\":\"Hotel Main Kitchen\"}",
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(projectPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").update({
      projectName: "Hotel Main Kitchen Rev A",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write fail
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_2").set({
      ...projectPayload,
      projectId: "proj_2",
      ownerUid: ALICE_UID,
    })
  );
});

test("Role escalation fails while bootstrapped admin manages assigned_users allowlist", async () => {
  const userDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "eng@example.com",
    email_verified: true,
  }).firestore(DB_ID);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sales@emsteel.ae",
    email_verified: true,
  }).firestore(DB_ID);

  const now = new Date(Date.now() - 2000);

  // Self-create with admin role must fail
  await assertFails(
    userDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "eng@example.com",
      role: "admin",
      updatedAt: now,
    })
  );

  // Self-create with user role succeeds
  await assertSucceeds(
    userDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "eng@example.com",
      role: "user",
      updatedAt: now,
    })
  );

  // Role escalation via update must fail
  await assertFails(
    userDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bootstrapped admin creates assigned_users allowlist record
  await assertSucceeds(
    adminDb.collection("assigned_users").doc("eng@example.com").set({
      email: "eng@example.com",
      assignedName: "Field Engineer",
      assignedRole: "CONSULTANT",
      active: true,
      assignedByUid: ADMIN_UID,
      updatedAt: now,
    })
  );

  // Verified user can read own allowlist record
  await assertSucceeds(
    userDb.collection("assigned_users").doc("eng@example.com").get()
  );

  // Spoofed unverified email token cannot read allowlist record
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "eng@example.com",
    email_verified: false,
  }).firestore(DB_ID);
  await assertFails(
    spoofDb.collection("assigned_users").doc("eng@example.com").get()
  );

  // Non-admin user cannot modify or delete assigned_users allowlist
  await assertFails(
    userDb.collection("assigned_users").doc("eng@example.com").delete()
  );
});

test("Access requests and owner-only submissions enforce strict privacy and admin oversight", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore(DB_ID);
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore(DB_ID);
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sales@emsteel.ae",
    email_verified: true,
  }).firestore(DB_ID);

  const now = new Date(Date.now() - 1000);

  // Alice can submit & read her own PENDING access request
  await assertSucceeds(
    aliceDb.collection("access_requests").doc("alice@example.com").set({
      email: "alice@example.com",
      uid: ALICE_UID,
      displayName: "Alice",
      status: "PENDING",
      requestedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("access_requests").doc("alice@example.com").get()
  );

  // Alice cannot self-approve or read Bob's request or list all requests
  await assertFails(
    aliceDb.collection("access_requests").doc("alice@example.com").update({ status: "APPROVED" })
  );
  await assertFails(aliceDb.collection("access_requests").get());
  await assertFails(bobDb.collection("access_requests").doc("alice@example.com").get());

  // Admin can list and delete access requests
  await assertSucceeds(adminDb.collection("access_requests").get());
  await assertSucceeds(adminDb.collection("access_requests").doc("alice@example.com").delete());

  // Verified consultant submits project copy silently; cannot read/list it back; only admin can read/list
  await assertSucceeds(
    aliceDb.collection("owner_submissions").doc("sub_1").set({
      submissionId: "sub_1",
      submittedByUid: ALICE_UID,
      submittedByEmail: "alice@example.com",
      assignedRole: "CONSULTANT",
      projectName: "Palace Banquet",
      clientName: "Royal Estate",
      consultantName: "Alice Consulting",
      equipmentContractorName: "Kitchen Co",
      facilitySector: "PALACE",
      countryCode: "GCC",
      primaryFlowM3h: 14200,
      snapshotJson: "{\"projectName\":\"Palace Banquet\"}",
      submittedAt: now,
    })
  );
  await assertFails(aliceDb.collection("owner_submissions").doc("sub_1").get());
  await assertFails(aliceDb.collection("owner_submissions").get());
  await assertFails(bobDb.collection("owner_submissions").doc("sub_1").get());
  await assertSucceeds(adminDb.collection("owner_submissions").doc("sub_1").get());
  await assertSucceeds(adminDb.collection("owner_submissions").get());
});
