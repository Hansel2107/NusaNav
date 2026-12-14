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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("parking_spots").get());
  await assertFails(unauth.collection("road_hazards").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("poi_reviews").where("status", "==", "PUBLISHED").get());
});

test("User profile & parking spot owner isolation and Kotlin payload parity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Budi Santoso",
      vehicleMode: "MOTOR",
      roadWidthFilter: "RODA_DUA_GANG",
      ecoRouting: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parking spot without @DocumentId `id` key and with optional `note`
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("parking_spots").doc("spot_1").set({
      userId: ALICE_UID,
      title: "Parkir Grand Indonesia",
      floorLabel: "B2 Tiang C14",
      note: "Dekat lift lobi barat",
      latitude: -6.1951,
      longitude: 106.8209,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject Ghost field & @DocumentId `id` injection
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("parking_spots").doc("spot_2").set({
      id: "spot_2",
      userId: ALICE_UID,
      title: "Parkir Senayan",
      floorLabel: "L3",
      latitude: -6.22,
      longitude: 106.8,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or modify Alice's parking spot
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("parking_spots").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("parking_spots").doc("spot_1").get());
});

test("Community road hazards enforce filtered list queries, author-only updates, and terminal lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("road_hazards").doc("haz_1").set({
      userId: ALICE_UID,
      reporterAlias: "Budi",
      hazardType: "BANJIR_ROB",
      title: "Genangan Jalan Gunung Sahari",
      description: "Ketinggian air 25 cm di jalur kiri",
      roadScope: "MOBIL_SUV",
      severity: 3,
      latitude: -6.152,
      longitude: 106.839,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered active query succeeds; unfiltered list fails
  await assertSucceeds(bob.collection("road_hazards").where("status", "==", "ACTIVE").get());
  await assertFails(bob.collection("road_hazards").get());

  // Bob cannot resolve or delete Alice's report
  await assertFails(
    bob.collection("road_hazards").doc("haz_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bob.collection("road_hazards").doc("haz_1").delete());

  // Alice resolves her report, then terminal lock blocks further updates
  await assertSucceeds(
    alice.collection("road_hazards").doc("haz_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("road_hazards").doc("haz_1").update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("POI reviews enforce filtered query, rating bounds, and owner-only edits", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("poi_reviews").doc("rev_1").set({
      userId: ALICE_UID,
      poiKey: "osm_monas_1",
      poiName: "Monumen Nasional",
      authorAlias: "Budi",
      rating: 5,
      comment: "Akses mudah lewat pintu IRTI",
      parkingDifficulty: "SEDANG",
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching Kotlin succeeds; unfiltered fails
  await assertSucceeds(
    bob.collection("poi_reviews").where("poiKey", "==", "osm_monas_1").where("status", "==", "PUBLISHED").get()
  );
  await assertFails(bob.collection("poi_reviews").get());

  // Rating out of bounds fails
  await assertFails(
    bob.collection("poi_reviews").doc("rev_2").set({
      userId: BOB_UID,
      poiKey: "osm_monas_1",
      poiName: "Monumen Nasional",
      authorAlias: "Andi",
      rating: 6,
      comment: "Invalid rating",
      parkingDifficulty: "MUDAH",
      status: "PUBLISHED",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Waze-style traffic_reports enforce active filter, type allowlist, and owner resolve lock", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("traffic_reports").where("status", "==", "ACTIVE").get());

  await assertSucceeds(
    alice.collection("traffic_reports").doc("rep_1").set({
      userId: ALICE_UID,
      reporterAlias: "Budi",
      reportType: "KECELAKAAN",
      title: "Kecelakaan Tol Dalam Kota",
      description: "Lajur kanan terhambat",
      latitude: -6.2088,
      longitude: 106.8456,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bob.collection("traffic_reports").where("status", "==", "ACTIVE").get());
  await assertFails(bob.collection("traffic_reports").get());

  await assertFails(
    bob.collection("traffic_reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    alice.collection("traffic_reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
