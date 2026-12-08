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

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

// 1. Unauthenticated bounds
test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("alarms").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("alarms").doc("a1").set({
      userId: ALICE_UID,
      category: "NAKSHATRA",
      targetIndex: 3,
      targetName: "Rohini",
      leadMinutes: 15,
      triggerEpochMillis: Date.now() + 3600000,
      transitionEpochMillis: Date.now() + 4500000,
      enabled: true,
      repeatNext: false,
      cityName: "New Delhi",
      note: "",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

// 2. User Preferences create, update, immutability, cross-user denial
test("Owner can create and partially update preferences; shadow/immutable writes fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      cityName: "New Delhi",
      region: "India",
      latitude: 28.6139,
      longitude: 77.209,
      timeZoneId: "Asia/Kolkata",
      tradition: "PURNIMANTA",
      themeMode: "SYSTEM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update switching to Amanta
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tradition: "AMANTA",
      themeMode: "DARK",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      tradition: "PURNIMANTA",
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Ghost field shadow update denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

// 3. Alarms CRUD, toggle update, validation bounds, future timestamp denial
test("Owner can manage Nakshatra/Rashi/Karana alarms; invalid payloads and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // List empty subcollection succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").get()
  );

  // Create valid Nakshatra alarm (no "id" key since Kotlin uses @DocumentId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_1").set({
      userId: ALICE_UID,
      category: "NAKSHATRA",
      targetIndex: 3,
      targetName: "Rohini",
      leadMinutes: 15,
      triggerEpochMillis: Date.now() + 7200000,
      transitionEpochMillis: Date.now() + 8100000,
      enabled: true,
      repeatNext: true,
      cityName: "Varanasi",
      note: "Auspicious start",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle enabled state
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_1").update({
      enabled: false,
      updatedAt: pastDate(1000),
    })
  );

  // Reject extra @DocumentId 'id' key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_2").set({
      id: "alarm_2",
      userId: ALICE_UID,
      category: "RASHI",
      targetIndex: 1,
      targetName: "Vrishabha",
      leadMinutes: 30,
      triggerEpochMillis: Date.now() + 7200000,
      transitionEpochMillis: Date.now() + 9000000,
      enabled: true,
      repeatNext: false,
      cityName: "New Delhi",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_3").set({
      userId: ALICE_UID,
      category: "KARANA",
      targetIndex: 0,
      targetName: "Bava",
      leadMinutes: 0,
      triggerEpochMillis: Date.now() + 7200000,
      transitionEpochMillis: Date.now() + 7200000,
      enabled: true,
      repeatNext: false,
      cityName: "New Delhi",
      note: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid category
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_4").set({
      userId: ALICE_UID,
      category: "TITHI",
      targetIndex: 0,
      targetName: "Pratipada",
      leadMinutes: 0,
      triggerEpochMillis: Date.now() + 7200000,
      transitionEpochMillis: Date.now() + 7200000,
      enabled: true,
      repeatNext: false,
      cityName: "New Delhi",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user list and delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("alarms").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alarms").doc("alarm_1").delete()
  );
});

// 4. Locations, Kundalis, and Bookmarks
test("Owner can save, list, and delete locations, kundalis, and devotional bookmarks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").doc("loc_1").set({
      userId: ALICE_UID,
      cityName: "Ujjain",
      region: "Madhya Pradesh, India",
      latitude: 23.1765,
      longitude: 75.7885,
      timeZoneId: "Asia/Kolkata",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kundalis").doc("kun_1").set({
      userId: ALICE_UID,
      personName: "Aarav Sharma",
      birthEpochMillis: 800000000000,
      birthTimeZoneId: "Asia/Kolkata",
      cityName: "Jaipur",
      latitude: 26.9124,
      longitude: 75.7873,
      lagnaSign: "Mesha",
      moonSign: "Vrishabha",
      nakshatraName: "Rohini",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("hanuman_chalisa").set({
      userId: ALICE_UID,
      itemId: "hanuman_chalisa",
      category: "CHALISA",
      title: "Shri Hanuman Chalisa",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("locations").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kundalis").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );

  // Bob cannot read Alice's subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("kundalis").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});
