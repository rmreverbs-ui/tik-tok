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

function validCareerPayload(uid, ts) {
  return {
    userId: uid,
    driverName: "Kamal Perera",
    moneyLkr: 2500,
    totalEarningsLkr: 2500,
    dailyEarningsLkr: 0,
    reputation: 100,
    completedRides: 0,
    distanceKm: 0.0,
    activeVehicleId: "classic_bajaj",
    ownedVehicleIds: ["classic_bajaj"],
    paintColorHex: "#D92B2B",
    engineLevel: 1,
    tankLevel: 1,
    suspensionLevel: 1,
    brakeLevel: 1,
    wheelStyle: "classic_steel",
    interiorTheme: "quilted_tan",
    exteriorDecal: "none",
    fuelPercent: 100.0,
    vehicleHealth: 100.0,
    voiceEnabled: true,
    sfxEnabled: true,
    language: "EN",
    weatherMode: "DYNAMIC",
    graphicsQuality: "HIGH",
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write career profile or trip logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("career").doc("main").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("career").doc("main").set(validCareerPayload(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trip_logs").get());
});

test("Owner can create and update Sri Lanka island coordinates, upgrades, language, and log inter-city trips", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").set(validCareerPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      moneyLkr: 4150,
      totalEarningsLkr: 4150,
      dailyEarningsLkr: 1650,
      reputation: 145,
      completedRides: 1,
      distanceKm: 18.4,
      brakeLevel: 2,
      wheelStyle: "alloy_gold",
      interiorTheme: "crimson_velvet",
      exteriorDecal: "lotus_stripe",
      language: "SI",
      weatherMode: "MIST",
      fuelPercent: 86.5,
      lastX: 280.0,
      lastZ: -720.0,
      lastHeading: 1.57,
      timeHours: 14.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trip_logs").doc("trip_1").set({
      userId: ALICE_UID,
      pickupZone: "Kandy Temple Square (Central)",
      dropoffZone: "Nuwara Eliya Lake Gregory (Central)",
      passengerName: "Nimali Silva",
      distanceMeters: 4250,
      fareLkr: 1650,
      rating: 5,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trip_logs").get()
  );
});

test("Rejects ghost fields, immutable createdAt edits, invalid weather/language enums, out-of-range island coords, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").set(validCareerPayload(ALICE_UID, created))
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      ghostAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      weatherMode: "SNOWSTORM",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      language: "FR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      lastX: 2500.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("career").doc("main").update({
      moneyLkr: 5000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("career").doc("main").set(validCareerPayload(BOB_UID, created))
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("career").doc("main").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("career").doc("main").update({
      moneyLkr: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("trip_logs").get());
});
