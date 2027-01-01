const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PASSENGER_UID = "passenger_123";
const DRIVER_UID = "driver_456";
const OTHER_UID = "other_789";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "saeedlkurram@gmail.com";
const BASE_FARES_PKR = {
  ECONOMY: 200,
  AC_RIDE: 280,
  CITY_TO_CITY: 1200,
  RICKSHAW: 120,
  MOTO: 60,
};

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

function sampleRidePayload(passengerUid = PASSENGER_UID) {
  const now = pastDate(10000);
  return {
    passengerUid,
    passengerName: "Saeed Ullah",
    passengerPhone: "+92 300 1234567",
    passengerPhotoUrl: "",
    pickupArea: "Hayatabad Phase 1",
    dropoffArea: "Saddar Bazar",
    pickupAreaUr: "حیات آباد فیز 1",
    dropoffAreaUr: "صدر بازار",
    distanceKm: 9.4,
    cityToCity: false,
    vehicleCategory: "ECONOMY",
    offeredFarePkr: 420,
    recommendedFarePkr: 420,
    status: "OPEN",
    commissionPkr: 0,
    paymentMethod: "CASH",
    note: "",
    scheduledAtMillis: Date.now() + 86400000,
    passengerCount: 2,
    returnTripDiscount: false,
    hospitalPriority: false,
    passengerRating: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleDriverPayload(ownerUid = DRIVER_UID, approved = true) {
  const now = pastDate(10000);
  return {
    ownerUid,
    name: "Tariq Khan",
    vehicleCategory: "AC_RIDE",
    vehicleModel: "Toyota Corolla GLi (White)",
    vehicleYear: 2021,
    vehiclePlate: "PEW-4821",
    rating: 4.9,
    tripsCount: 412,
    walletBalancePkr: 3250,
    totalCommissionPaidPkr: 4800,
    online: true,
    approved,
    blocked: false,
    kycStatus: approved ? "APPROVED" : "PENDING",
    avatarKey: "avatar_1",
    city: "Peshawar",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleBidPayload(rideId, passengerUid = PASSENGER_UID, driverUid = DRIVER_UID) {
  const now = pastDate(5000);
  return {
    rideId,
    passengerUid,
    driverUid,
    driverId: "drv_1",
    driverName: "Tariq Khan",
    vehicleModel: "Toyota Corolla GLi (White)",
    vehicleYear: 2021,
    vehiclePlate: "PEW-4821",
    vehicleCategory: "AC_RIDE",
    driverRating: 4.9,
    driverTrips: 412,
    avatarKey: "avatar_1",
    offeredFarePkr: 450,
    etaMinutes: 3,
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rides").get());
  await assertFails(unauthDb.collection("drivers").get());
  await assertFails(unauthDb.collection("bids").get());
  await assertFails(unauthDb.collection("users").doc(PASSENGER_UID).get());
  await assertFails(unauthDb.collection("rides").doc("ride_1").set(sampleRidePayload()));
});

test("Users: owner CRUD succeeds, cross-user read/write & shadow fields denied", async () => {
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    pDb.collection("users").doc(PASSENGER_UID).set({
      userId: PASSENGER_UID,
      displayName: "Saeed Ullah",
      email: "saeed@example.com",
      phone: "+92 300 1234567",
      activeRole: "PASSENGER",
      activeLanguage: "en",
      darkMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial preference update
  await assertSucceeds(
    pDb.collection("users").doc(PASSENGER_UID).update({
      activeLanguage: "ur",
      darkMode: true,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(otherDb.collection("users").doc(PASSENGER_UID).get());
  await assertFails(otherDb.collection("users").doc(PASSENGER_UID).update({ darkMode: false, updatedAt: pastDate(500) }));

  // Shadow field injection denied
  await assertFails(
    pDb.collection("users").doc(PASSENGER_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  // Future timestamp rejected
  await assertFails(
    pDb.collection("users").doc(PASSENGER_UID).update({
      darkMode: false,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // User CANNOT self-unblock or toggle blocked field
  await assertFails(
    pDb.collection("users").doc(PASSENGER_UID).update({
      blocked: true,
      updatedAt: pastDate(400),
    })
  );
  // Verified Admin CAN suspend/restore user account
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("users").doc(PASSENGER_UID).update({
      blocked: true,
      updatedAt: pastDate(300),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(PASSENGER_UID).update({
      blocked: false,
      updatedAt: pastDate(200),
    })
  );
});

test("Config: signed-in can read, only verified admin can write (spoofed email rejected)", async () => {
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = pastDate(5000);
  await assertFails(
    pDb.collection("config").doc("global").set({
      commissionPercent: 10,
      baseFaresPkr: BASE_FARES_PKR,
      updatedBy: PASSENGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    spoofedAdminDb.collection("config").doc("global").set({
      commissionPercent: 10,
      baseFaresPkr: BASE_FARES_PKR,
      updatedBy: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("config").doc("global").set({
      commissionPercent: 10,
      baseFaresPkr: BASE_FARES_PKR,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(pDb.collection("config").doc("global").get());
  await assertFails(pDb.collection("config").get());
  await assertSucceeds(
    realAdminDb.collection("config").doc("global").update({
      commissionPercent: 12,
      updatedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );
});

test("Drivers & Private Contact: zero-trust onboarding, CNIC/license PII isolated, admin approval", async () => {
  const dDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  // Non-admin CANNOT self-approve, start online, or mint starting wallet balance
  await assertFails(dDb.collection("drivers").doc("drv_cheat").set(sampleDriverPayload(DRIVER_UID, true)));
  await assertFails(
    dDb.collection("drivers").doc("drv_cheat_bal").set({
      ...sampleDriverPayload(DRIVER_UID, false),
      online: false,
      walletBalancePkr: 5000,
      tripsCount: 0,
    })
  );

  // Non-admin registers pending driver with approved=false, online=false, walletBalancePkr=0, tripsCount=0, free trial 10/3
  const pendingDriverPayload = {
    ...sampleDriverPayload(DRIVER_UID, false),
    online: false,
    walletBalancePkr: 0,
    totalCommissionPaidPkr: 0,
    tripsCount: 0,
    freeIntracityLeft: 10,
    freeCityToCityLeft: 3,
  };
  await assertSucceeds(dDb.collection("drivers").doc("drv_pending").set(pendingDriverPayload));

  // Non-admin CANNOT self-approve, unblock, or inflate free trial counters
  await assertFails(
    dDb.collection("drivers").doc("drv_pending").update({
      approved: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    dDb.collection("drivers").doc("drv_pending").update({
      walletBalancePkr: 5000,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    dDb.collection("drivers").doc("drv_cheat_trial").set({
      ...pendingDriverPayload,
      freeIntracityLeft: 10,
      freeCityToCityLeft: 10,
    })
  );
  // Client-side edits to settlement counters are denied; settlement is atomic with ride completion.
  await assertFails(
    dDb.collection("drivers").doc("drv_pending").update({
      freeIntracityLeft: 9,
      tripsCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    dDb.collection("drivers").doc("drv_pending").update({
      freeIntracityLeft: 10,
      updatedAt: pastDate(500),
    })
  );

  // Store private phone + CNIC + license
  await assertSucceeds(
    dDb.collection("drivers").doc("drv_pending").collection("private").doc("contact").set({
      ownerUid: DRIVER_UID,
      phone: "+92 301 5542198",
      cnicNumber: "17301-1234567-1",
      licenseNumber: "PEW-DRV-9981",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can create an approved driver directly and approve pending driver
  await assertSucceeds(realAdminDb.collection("drivers").doc("drv_1").set({
    ...sampleDriverPayload(ADMIN_UID, true),
  }));
  await assertSucceeds(
    realAdminDb.collection("drivers").doc("drv_pending").update({
      approved: true,
      kycStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Create another unapproved driver to test read isolation
  await assertSucceeds(dDb.collection("drivers").doc("drv_still_pending").set(pendingDriverPayload));
  await assertFails(dDb.collection("drivers").doc("drv_still_pending").delete());

  // Passenger can query approved drivers, NOT unfiltered list, unapproved driver, or private CNIC/license
  await assertSucceeds(pDb.collection("drivers").where("approved", "==", true).get());
  await assertFails(pDb.collection("drivers").get());
  await assertFails(pDb.collection("drivers").doc("drv_still_pending").get());
  await assertFails(pDb.collection("drivers").doc("drv_pending").collection("private").doc("contact").get());

  // Driver owner and verified Admin can read private contact (CNIC/License/Phone)
  await assertSucceeds(dDb.collection("drivers").where("ownerUid", "==", DRIVER_UID).get());
  await assertSucceeds(dDb.collection("drivers").doc("drv_pending").collection("private").doc("contact").get());
  await assertSucceeds(realAdminDb.collection("drivers").doc("drv_pending").collection("private").doc("contact").get());
});

test("ride metadata accepts scheduled shared intercity bookings and enforces Bike/Mini floors", async () => {
  const db = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  await assertSucceeds(
    db.collection("rides").doc("scheduled_intercity").set({
      ...sampleRidePayload(),
      cityToCity: true,
      vehicleCategory: "CITY_TO_CITY",
      offeredFarePkr: 1200,
      recommendedFarePkr: 1200,
      passengerCount: 4,
      returnTripDiscount: true,
    })
  );
  await assertFails(
    db.collection("rides").doc("bike_below_floor").set({
      ...sampleRidePayload(),
      vehicleCategory: "MOTO",
      offeredFarePkr: 99,
      recommendedFarePkr: 99,
    })
  );
  await assertSucceeds(
    db.collection("rides").doc("bike_at_floor").set({
      ...sampleRidePayload(),
      vehicleCategory: "MOTO",
      offeredFarePkr: 100,
      recommendedFarePkr: 100,
    })
  );
  await assertFails(
    db.collection("rides").doc("mini_below_floor").set({
      ...sampleRidePayload(),
      offeredFarePkr: 149,
      recommendedFarePkr: 149,
    })
  );
});

test("Rides lifecycle: create, bid, accept, advance, complete, terminal lock & rating", async () => {
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const dDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("drivers").doc("drv_1").set({
      ...sampleDriverPayload(DRIVER_UID, true),
      freeIntracityLeft: 0,
      freeCityToCityLeft: 0,
    });
  });

  // Passenger creates OPEN ride (NO @DocumentId `id` field)
  await assertSucceeds(pDb.collection("rides").doc("ride_1").set(sampleRidePayload()));
  await assertFails(
    pDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(9000),
    })
  );

  // Extra `id` field rejected
  await assertFails(
    pDb.collection("rides").doc("ride_extra").set({
      ...sampleRidePayload(),
      id: "ride_extra",
    })
  );

  // Query alignment: filtered queries pass, unfiltered list fails for non-admin
  await assertSucceeds(pDb.collection("rides").where("passengerUid", "==", PASSENGER_UID).get());
  await assertSucceeds(dDb.collection("rides").where("status", "==", "OPEN").get());
  await assertFails(otherDb.collection("rides").get());

  // Driver places a bid
  await assertSucceeds(dDb.collection("bids").doc("bid_1").set(sampleBidPayload("ride_1")));
  await assertSucceeds(pDb.collection("bids").where("passengerUid", "==", PASSENGER_UID).get());
  await assertSucceeds(dDb.collection("bids").where("driverUid", "==", DRIVER_UID).get());
  await assertFails(otherDb.collection("bids").get());

  // Passenger accepts bid & updates ride
  await assertSucceeds(
    pDb.collection("bids").doc("bid_1").update({ status: "ACCEPTED", updatedAt: pastDate(1000) })
  );
  // Invalid non-4-digit startPin rejected
  await assertFails(
    pDb.collection("rides").doc("ride_1").update({
      status: "ACCEPTED",
      acceptedDriverUid: DRIVER_UID,
      acceptedDriverId: "drv_1",
      acceptedDriverName: "Tariq Khan",
      acceptedDriverPlate: "PEW-4821",
      acceptedDriverModel: "Toyota Corolla GLi (White)",
      acceptedDriverYear: 2021,
      acceptedDriverRating: 4.9,
      acceptedDriverAvatar: "avatar_1",
      acceptedDriverPhone: "+92 301 5542198",
      acceptedFarePkr: 450,
      commissionPkr: 45,
      startPin: "abc",
      updatedAt: pastDate(1000),
    })
  );
  // Passenger-controlled ride acceptance must use the configured commission, not an arbitrary value.
  await assertFails(
    pDb.collection("rides").doc("ride_1").update({
      status: "ACCEPTED",
      acceptedDriverUid: DRIVER_UID,
      acceptedDriverId: "drv_1",
      acceptedDriverName: "Tariq Khan",
      acceptedDriverPlate: "PEW-4821",
      acceptedDriverModel: "Toyota Corolla GLi (White)",
      acceptedDriverYear: 2021,
      acceptedDriverRating: 4.9,
      acceptedDriverAvatar: "avatar_1",
      acceptedDriverPhone: "+92 301 5542198",
      acceptedFarePkr: 450,
      commissionPkr: 44,
      startPin: "4829",
      updatedAt: pastDate(1000),
    })
  );

  // Passenger accepts bid & sets valid 4-digit startPin
  await assertSucceeds(
    pDb.collection("rides").doc("ride_1").update({
      status: "ACCEPTED",
      acceptedDriverUid: DRIVER_UID,
      acceptedDriverId: "drv_1",
      acceptedDriverName: "Tariq Khan",
      acceptedDriverPlate: "PEW-4821",
      acceptedDriverModel: "Toyota Corolla GLi (White)",
      acceptedDriverYear: 2021,
      acceptedDriverRating: 4.9,
      acceptedDriverAvatar: "avatar_1",
      acceptedDriverPhone: "+92 301 5542198",
      acceptedFarePkr: 450,
      commissionPkr: 45,
      startPin: "4829",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    pDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(900),
    })
  );

  // Third party cannot read private accepted ride or hijack it
  await assertFails(otherDb.collection("rides").doc("ride_1").get());
  await assertFails(otherDb.collection("rides").doc("ride_1").update({ status: "CANCELLED", updatedAt: pastDate(500) }));

  // Chat message between passenger and driver works; outsider blocked
  await assertSucceeds(
    pDb.collection("ride_messages").doc("msg_1").set({
      rideId: "ride_1",
      passengerUid: PASSENGER_UID,
      driverUid: DRIVER_UID,
      senderUid: PASSENGER_UID,
      senderRole: "PASSENGER",
      senderName: "Saeed Ullah",
      text: "Gate 2 par aa jayein",
      createdAt: pastDate(1000),
    })
  );
  await assertFails(otherDb.collection("ride_messages").where("passengerUid", "==", PASSENGER_UID).get());

  await assertSucceeds(
    dDb.collection("rides").doc("ride_1").update({
      status: "ARRIVED",
      updatedAt: pastDate(700),
    })
  );
  await assertSucceeds(
    dDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(600),
    })
  );

  // Drivers cannot edit balances directly; the ride, driver balance and ledger settle atomically.
  await assertFails(
    dDb.collection("drivers").doc("drv_1").update({
      walletBalancePkr: 999999,
      updatedAt: pastDate(550),
    })
  );
  const settlement = dDb.batch();
  settlement.update(dDb.collection("rides").doc("ride_1"), {
    status: "COMPLETED",
    walletSettled: true,
    updatedAt: pastDate(500),
  });
  settlement.update(dDb.collection("drivers").doc("drv_1"), {
    walletBalancePkr: 3205,
    totalCommissionPaidPkr: 4845,
    tripsCount: 413,
    freeIntracityLeft: 0,
    freeCityToCityLeft: 0,
    lastSettledRideId: "ride_1",
    online: true,
    updatedAt: pastDate(500),
  });
  const ledger = dDb.collection("users").doc(DRIVER_UID).collection("wallet_transactions");
  settlement.set(ledger.doc("ride_1_fare"), {
    driverId: "drv_1",
    rideId: "ride_1",
    type: "FARE_EARNED",
    amountPkr: 450,
    descriptionEn: "Hayatabad to Saddar",
    descriptionUr: "Hayatabad to Saddar",
    createdAt: pastDate(500),
  });
  settlement.set(ledger.doc("ride_1_commission"), {
    driverId: "drv_1",
    rideId: "ride_1",
    type: "COMMISSION_DEDUCTED",
    amountPkr: -45,
    descriptionEn: "Platform commission",
    descriptionUr: "Platform commission",
    createdAt: pastDate(500),
  });
  await assertSucceeds(settlement.commit());

  // Completed ride is terminal; ratings remain limited to the ride participants.
  await assertFails(
    dDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    pDb.collection("rides").doc("ride_1").update({
      passengerRating: 5,
      updatedAt: pastDate(100),
    })
  );
  // Assigned driver can rate passenger on COMPLETED ride; outsider cannot
  await assertFails(
    otherDb.collection("rides").doc("ride_1").update({
      driverRating: 1,
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(
    dDb.collection("rides").doc("ride_1").update({
      driverRating: 5,
      updatedAt: pastDate(50),
    })
  );

  await assertSucceeds(pDb.collection("rides").doc("ride_cancel").set(sampleRidePayload()));
  await assertSucceeds(
    pDb.collection("rides").doc("ride_cancel").update({
      status: "CANCELLED",
      note: "[Cancelled: Plans changed]",
      updatedAt: pastDate(40),
    })
  );
  await assertFails(pDb.collection("rides").doc("ride_cancel").delete());
});

test("Wallet transactions: strictly scoped to owner user subcollection", async () => {
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Empty subcollection list must succeed for owner
  await assertSucceeds(pDb.collection("users").doc(PASSENGER_UID).collection("wallet_transactions").get());
  await assertFails(otherDb.collection("users").doc(PASSENGER_UID).collection("wallet_transactions").get());

  await assertFails(
    pDb.collection("users").doc(PASSENGER_UID).collection("wallet_transactions").doc("tx_1").set({
      driverId: "drv_1",
      rideId: "ride_1",
      type: "FARE_EARNED",
      amountPkr: 450,
      descriptionEn: "Hayatabad → Saddar",
      descriptionUr: "حیات آباد ← صدر",
      createdAt: pastDate(1000),
    })
  );
  // Non-admin users cannot mint or alter wallet ledger entries.
  await assertFails(
    pDb.collection("users").doc(PASSENGER_UID).collection("wallet_transactions").doc("tx_1").update({
      amountPkr: 99999,
    })
  );
});

test("Wallet top-ups: driver submits PENDING, non-admin blocked from approving, admin approves & credits ledger", async () => {
  const dDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastDate(5000);

  // Driver registers a pending driver record first
  await assertSucceeds(dDb.collection("drivers").doc("drv_topup").set({
    ...sampleDriverPayload(DRIVER_UID, false),
    online: false,
    walletBalancePkr: 0,
    totalCommissionPaidPkr: 0,
    tripsCount: 0,
  }));

  // Driver submits EasyPaisa top-up request as PENDING
  await assertSucceeds(dDb.collection("wallet_topups").doc("top_1").set({
    driverUid: DRIVER_UID,
    driverId: "drv_topup",
    driverName: "Tariq Khan",
    amountPkr: 1000,
    method: "EASYPAISA",
    referenceTid: "EP84920144",
    status: "PENDING",
    createdAt: now,
    updatedAt: now,
  }));

  // Driver CANNOT self-approve top-up or create pre-APPROVED request
  await assertFails(dDb.collection("wallet_topups").doc("top_cheat").set({
    driverUid: DRIVER_UID,
    driverId: "drv_topup",
    driverName: "Tariq Khan",
    amountPkr: 5000,
    method: "JAZZCASH",
    referenceTid: "JC11122233",
    status: "APPROVED",
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(dDb.collection("wallet_topups").doc("top_1").update({
    status: "APPROVED",
    reviewedBy: DRIVER_UID,
    updatedAt: pastDate(1000),
  }));

  // Outsider cannot read driver's top-up request
  await assertFails(otherDb.collection("wallet_topups").doc("top_1").get());
  await assertSucceeds(dDb.collection("wallet_topups").where("driverUid", "==", DRIVER_UID).get());

  // Verified Admin approves top-up and writes TOP_UP transaction in driver's wallet ledger
  await assertSucceeds(realAdminDb.collection("wallet_topups").doc("top_1").update({
    status: "APPROVED",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(1000),
  }));
  await assertSucceeds(
    realAdminDb.collection("users").doc(DRIVER_UID).collection("wallet_transactions").doc("tx_top_1").set({
      driverId: "drv_topup",
      type: "TOP_UP",
      amountPkr: 1000,
      descriptionEn: "EasyPaisa Top-Up Approved (EP84920144)",
      descriptionUr: "ایزی پیسہ بیلنس منظور",
      createdAt: pastDate(500),
    })
  );
  // Cannot re-update already APPROVED top-up
  await assertFails(realAdminDb.collection("wallet_topups").doc("top_1").update({
    status: "REJECTED",
    reviewedBy: ADMIN_UID,
    updatedAt: pastDate(200),
  }));
});

test("All-Pakistan city field on rides and proofImageBase64 bounds on wallet_topups", async () => {
  const pDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const dDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const now = pastDate(5000);

  // Valid city on ride succeeds; oversized city rejected
  await assertSucceeds(
    pDb.collection("rides").doc("ride_lahore").set({
      ...sampleRidePayload(),
      city: "Lahore",
    })
  );
  await assertFails(
    pDb.collection("rides").doc("ride_bad_city").set({
      ...sampleRidePayload(),
      city: "X".repeat(65),
    })
  );

  // Driver registers a pending driver record first (required by exists() rule)
  await assertSucceeds(dDb.collection("drivers").doc("drv_topup").set({
    ...sampleDriverPayload(DRIVER_UID, false),
    city: "Karachi",
    online: false,
    walletBalancePkr: 0,
    totalCommissionPaidPkr: 0,
    tripsCount: 0,
  }));

  // Valid driverCity + compact base64 proof succeeds
  await assertSucceeds(
    dDb.collection("wallet_topups").doc("top_with_proof").set({
      driverUid: DRIVER_UID,
      driverId: "drv_topup",
      driverName: "Usman Ali",
      driverCity: "Karachi",
      amountPkr: 1500,
      method: "JAZZCASH",
      referenceTid: "JC99887766",
      proofImageBase64: "data_mock_base64_receipt_ok",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized proofImageBase64 (> 140000 chars) rejected
  await assertFails(
    dDb.collection("wallet_topups").doc("top_huge_proof").set({
      driverUid: DRIVER_UID,
      driverId: "drv_topup",
      driverName: "Usman Ali",
      driverCity: "Karachi",
      amountPkr: 1500,
      method: "EASYPAISA",
      referenceTid: "EP99887766",
      proofImageBase64: "A".repeat(140005),
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
});
