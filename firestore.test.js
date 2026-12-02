const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_driver";
const BOB_UID = "bob_passenger";
const CHARLIE_UID = "charlie_outsider";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Aarav Sharma",
    email: "aarav@techcorp.in",
    companyName: "TechCorp India",
    roleType: "EMPLOYEE",
    homeHub: "Indiranagar",
    workHub: "Whitefield ITPL",
    city: "Bengaluru",
    walletBalanceInr: 1500,
    ratingAvg: 4.9,
    ratingCount: 12,
    tripsCompleted: 14,
    co2SavedKg: 42.5,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRidePayload(driverId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    driverId,
    driverName: "Aarav Sharma",
    driverCompany: "TechCorp India",
    driverRole: "EMPLOYEE",
    driverRating: 4.9,
    rideScope: "INTERCITY",
    originCity: "Mumbai",
    originHub: "BKC Corporate Hub",
    destinationCity: "Pune",
    destinationHub: "Hinjewadi Phase 2",
    corridorLabel: "Mumbai BKC -> Pune Hinjewadi",
    departureLabel: "07:30 AM",
    departureEpochMs: Date.now() + 3600000,
    distanceKm: 152,
    fareInr: 420,
    totalSeats: 3,
    availableSeats: 3,
    vehicleModel: "Tata Nexon EV",
    vehiclePlate: "MH12AB4567",
    status: "OPEN",
    passengerIds: [],
    liveProgress: 0.0,
    liveLat: 19.065,
    liveLng: 72.868,
    currentWaypoint: "BKC Corporate Hub",
    etaMinutes: 185,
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

test("Unauthenticated access is denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rides").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("bookings").where("passengerId", "==", BOB_UID).get());
  await assertFails(
    unauthDb.collection("rides").doc("ride_1").set(validRidePayload(ALICE_UID))
  );
});

test("User profile PII is strictly isolated to owner and rejects ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Partial update of wallet balance succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceInr: 2500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
});

test("Ride creation, open-ride query, driver live tracking, and passenger seat booking work securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").set(validRidePayload(ALICE_UID))
  );

  // Rejects @DocumentId 'id' field in payload
  await assertFails(
    aliceDb.collection("rides").doc("ride_bad").set({
      ...validRidePayload(ALICE_UID),
      id: "ride_bad",
    })
  );

  // Filtered discovery query succeeds; unfiltered scraping fails
  await assertSucceeds(aliceDb.collection("rides").where("status", "==", "OPEN").get());
  await assertFails(charlieDb.collection("rides").get());

  // Bob books 1 seat cleanly (action 2)
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      availableSeats: 2,
      passengerIds: [BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot hijack fare or status
  await assertFails(
    bobDb.collection("rides").doc("ride_1").update({
      fareInr: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Driver Alice updates live tracking and status
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      liveProgress: 0.45,
      liveLat: 18.75,
      liveLng: 73.4,
      currentWaypoint: "Lonavala Expressway Plaza",
      etaMinutes: 95,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Driver logs live checkpoint
  await assertSucceeds(
    aliceDb
      .collection("rides")
      .doc("ride_1")
      .collection("checkpoints")
      .doc("cp_1")
      .set({
        rideId: "ride_1",
        driverId: ALICE_UID,
        passengerIds: [BOB_UID],
        label: "Lonavala Expressway Plaza",
        lat: 18.75,
        lng: 73.4,
        progress: 0.45,
        etaMinutes: 95,
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Passenger Bob can read checkpoint; outsider Charlie cannot
  await assertSucceeds(
    bobDb
      .collection("rides")
      .doc("ride_1")
      .collection("checkpoints")
      .where("passengerIds", "array-contains", BOB_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("rides")
      .doc("ride_1")
      .collection("checkpoints")
      .doc("cp_1")
      .get()
  );
});

test("Bookings and safety ratings enforce participant ownership and terminal checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").set(validRidePayload(ALICE_UID))
  );

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.collection("bookings").doc("booking_1").set({
      rideId: "ride_1",
      driverId: ALICE_UID,
      driverName: "Aarav Sharma",
      passengerId: BOB_UID,
      passengerName: "Priya Nair",
      passengerCompany: "FinEdge Corp",
      corridorLabel: "Mumbai BKC -> Pune Hinjewadi",
      rideScope: "INTERCITY",
      departureLabel: "07:30 AM",
      seatsBooked: 1,
      totalFareInr: 420,
      paymentMethod: "UPI",
      paymentStatus: "SETTLED",
      transactionRef: "UPI99281726",
      boardingOtp: "4829",
      status: "CONFIRMED",
      driverRated: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider Charlie cannot read or tamper with booking
  await assertFails(charlieDb.collection("bookings").doc("booking_1").get());

  // Driver marks trip completed
  await assertSucceeds(
    aliceDb.collection("bookings").doc("booking_1").update({
      status: "COMPLETED",
      paymentStatus: "SETTLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Passenger submits safety rating
  await assertSucceeds(
    bobDb.collection("ratings").doc("rating_1").set({
      bookingId: "booking_1",
      rideId: "ride_1",
      raterId: BOB_UID,
      rateeId: ALICE_UID,
      raterName: "Priya Nair",
      score: 5,
      safetyScore: 5,
      punctualityScore: 5,
      tags: ["Verified Corp ID", "Smooth Driving"],
      comment: "Punctual and very safe expressway drive.",
      createdAt: new Date(Date.now() - 300),
    })
  );

  // Tampered future timestamp fails
  await assertFails(
    bobDb.collection("ratings").doc("rating_future").set({
      bookingId: "booking_1",
      rideId: "ride_1",
      raterId: BOB_UID,
      rateeId: ALICE_UID,
      raterName: "Priya Nair",
      score: 5,
      safetyScore: 5,
      punctualityScore: 5,
      tags: ["Safe"],
      createdAt: new Date(Date.now() + 120000),
    })
  );
});
