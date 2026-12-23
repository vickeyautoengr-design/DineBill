const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";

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

function sampleMenuItemPayload(now) {
  return {
    name: "Idli",
    pricePaise: 1500,
    category: "Tiffin",
    available: true,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleCashBillPayload(now) {
  return {
    billNumber: 1,
    billCode: "BILL-0001",
    dateKey: "2026-12-23",
    monthKey: "2026-12",
    displayTime: "09:30 AM",
    items: [
      {
        itemId: "idli_1",
        name: "Idli",
        unitPricePaise: 1500,
        quantity: 2,
        lineTotalPaise: 3000,
      },
      {
        itemId: "dosa_1",
        name: "Dosa",
        unitPricePaise: 5000,
        quantity: 1,
        lineTotalPaise: 5000,
      },
      {
        itemId: "coffee_1",
        name: "Coffee",
        unitPricePaise: 1500,
        quantity: 2,
        lineTotalPaise: 3000,
      },
    ],
    itemCount: 5,
    subtotalPaise: 11000,
    grandTotalPaise: 11000,
    paymentMethod: "CASH",
    paymentStatus: "PAID",
    cashReceivedPaise: 20000,
    balanceReturnedPaise: 9000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleUpiBillPayload(now) {
  return {
    billNumber: 2,
    billCode: "BILL-0002",
    dateKey: "2026-12-23",
    monthKey: "2026-12",
    displayTime: "10:15 AM",
    items: [
      {
        itemId: "meals_1",
        name: "Meals",
        unitPricePaise: 12000,
        quantity: 1,
        lineTotalPaise: 12000,
      },
    ],
    itemCount: 1,
    subtotalPaise: 12000,
    grandTotalPaise: 12000,
    paymentMethod: "UPI",
    paymentStatus: "PAID",
    cashReceivedPaise: 0,
    balanceReturnedPaise: 0,
    upiReference: "GPay #4821",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/menuItems`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/bills`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("item_1")
      .set(sampleMenuItemPayload(now))
  );
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_1")
      .set(sampleCashBillPayload(now))
  );
});

test("Owner can CRUD menuItems; rejects cross-user, ghost keys, @DocumentId id key, and invalid prices", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Empty list query succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/menuItems`).get());

  // Valid create
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_1")
      .set(sampleMenuItemPayload(now))
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/menuItems`).doc("idli_1").update({
      name: "Soft Idli",
      pricePaise: 2000,
      available: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_bad")
      .set({ ...sampleMenuItemPayload(now), ghost: true })
  );

  // Reject explicit id key (DocumentId invariant)
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_id")
      .set({ ...sampleMenuItemPayload(now), id: "idli_id" })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_future")
      .set(sampleMenuItemPayload(new Date(Date.now() + 60000)))
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/menuItems`).doc("idli_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid zero/negative price
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_zero")
      .set({ ...sampleMenuItemPayload(now), pricePaise: 0 })
  );

  // Cross-user read/write/delete rejected
  await assertFails(bobDb.collection(`users/${ALICE_UID}/menuItems`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/menuItems`).doc("idli_1").get()
  );
  await assertFails(
    bobDb
      .collection(`users/${ALICE_UID}/menuItems`)
      .doc("idli_1")
      .update({ pricePaise: 100, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/menuItems`).doc("idli_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/menuItems`).doc("idli_1").delete()
  );
});

test("Owner can create and read restaurant settings; updates preserve createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("profile").set({
      restaurantName: "DineBill Kitchen",
      address: "12 MG Road, Chennai",
      phone: "9876543210",
      receiptFooter: "Thank you! Visit again.",
      nextBillNumber: 1,
      menuSeeded: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("profile").update({
      nextBillNumber: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("profile").update({
      menuSeeded: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/settings`).doc("profile").get()
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/settings`).doc("profile").delete()
  );
});

test("Owner can create valid Cash & UPI bills; paid bills are immutable and reject math tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Empty list query succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/bills`).get());

  // Valid cash bill (₹110, received ₹200, balance ₹90)
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_1")
      .set(sampleCashBillPayload(now))
  );

  // Valid UPI bill with optional upiReference
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_2")
      .set(sampleUpiBillPayload(now))
  );

  // Reject wrong cash balance calculation
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_bad_bal")
      .set({ ...sampleCashBillPayload(now), balanceReturnedPaise: 5000 })
  );

  // Reject insufficient cash received
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_low_cash")
      .set({
        ...sampleCashBillPayload(now),
        cashReceivedPaise: 5000,
        balanceReturnedPaise: 0,
      })
  );

  // Reject UPI bill carrying non-zero cash fields
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .doc("bill_bad_upi")
      .set({ ...sampleUpiBillPayload(now), cashReceivedPaise: 12000 })
  );

  // Reject update or delete on paid bills (immutable terminal state)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/bills`).doc("bill_1").update({
      grandTotalPaise: 1000,
      subtotalPaise: 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/bills`).doc("bill_1").delete()
  );

  // Cross-user read rejected
  await assertFails(bobDb.collection(`users/${ALICE_UID}/bills`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/bills`).doc("bill_1").get()
  );

  // Aligned date/month queries succeed for owner
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .where("dateKey", "==", "2026-12-23")
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/bills`)
      .where("monthKey", "==", "2026-12")
      .get()
  );
});

const ADMIN_UID = "admin_owner_0";
const ADMIN_EMAIL = "vickeyautoengr@gmail.com";
const DEVICE_HASH_1 = "a".repeat(64);
const DEVICE_HASH_2 = "b".repeat(64);

function sampleShopPayload(uid, email, now, overrides = {}) {
  return {
    ownerUid: uid,
    email,
    displayName: "Shop Owner",
    shopName: "Annapoorna Tiffin",
    phone: "9876543210",
    deviceIdHash: DEVICE_HASH_1,
    deviceLabel: "Samsung SM-A145F",
    plan: "TRIAL",
    status: "ACTIVE",
    trialEndsAtMillis: Date.now() + 7 * 86400000,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Shops: self-registration locks device as TRIAL; rejects self-upgrade, cross-user access, and spoofed admin", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("shops").doc(ALICE_UID).set(sampleShopPayload(ALICE_UID, "alice@example.com", now))
  );

  await assertFails(
    bobDb.collection("shops").doc(BOB_UID).set(
      sampleShopPayload(BOB_UID, "bob@example.com", now, { plan: "OFFLINE" })
    )
  );
  await assertFails(
    bobDb.collection("shops").doc(BOB_UID).set(
      sampleShopPayload(BOB_UID, "bob@example.com", now, { plan: "SUBSCRIPTION" })
    )
  );

  await assertFails(
    bobDb.collection("shops").doc(BOB_UID).set(
      sampleShopPayload(BOB_UID, "bob@example.com", now, { deviceIdHash: "" })
    )
  );

  await assertFails(
    bobDb.collection("shops").doc(BOB_UID).set(
      sampleShopPayload(BOB_UID, "bob@example.com", now, {
        trialEndsAtMillis: Date.now() + 30 * 86400000,
      })
    )
  );

  await assertSucceeds(aliceDb.collection("shops").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("shops").doc(ALICE_UID).update({
      shopName: "Annapoorna Express",
      phone: "9999999999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("shops").doc(ALICE_UID).update({
      plan: "OFFLINE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("shops").doc(ALICE_UID).update({
      deviceIdHash: DEVICE_HASH_2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(unauthDb.collection("shops").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("shops").get());
  await assertFails(bobDb.collection("shops").doc(ALICE_UID).get());
  await assertFails(spoofAdminDb.collection("shops").get());

  await assertSucceeds(adminDb.collection("shops").get());
  await assertSucceeds(
    adminDb.collection("shops").doc(ALICE_UID).update({
      plan: "OFFLINE",
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("shops").doc(ALICE_UID).update({
      deviceIdHash: "",
      deviceLabel: "",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertSucceeds(
    aliceDb.collection("shops").doc(ALICE_UID).update({
      deviceIdHash: DEVICE_HASH_2,
      deviceLabel: "OnePlus Nord",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    aliceDb.collection("shops").doc(ALICE_UID).update({
      deviceIdHash: DEVICE_HASH_1,
      deviceLabel: "Other Phone",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertFails(aliceDb.collection("shops").doc(ALICE_UID).delete());
});

