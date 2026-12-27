const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_123";
const OTHER_UID = "other_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write office data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(OWNER_UID).get());
  await assertFails(unauth.collection("users").doc(OWNER_UID).collection("orders").get());
});

test("Cross-user isolation blocks other authenticated accounts", async () => {
  const now = new Date(Date.now() - 2000);
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const other = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    owner.collection("users").doc(OWNER_UID).set({
      userId: OWNER_UID,
      officeName: "دفتر مهندسی دقیق",
      activeRole: "ADMIN",
      orderSequence: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(other.collection("users").doc(OWNER_UID).get());
  await assertFails(other.collection("users").doc(OWNER_UID).collection("orders").get());
});

test("Owner can create and update valid order and immutable history", async () => {
  const now = new Date(Date.now() - 2000);
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const orderRef = owner.collection("users").doc(OWNER_UID).collection("orders").doc("ord_1");

  await assertSucceeds(
    orderRef.set({
      fileNumber: "1405-001",
      clientId: "cli_1",
      clientName: "علی رضایی",
      clientPhone: "09121234567",
      orderDateJalali: "1405/10/06",
      orderEpochDay: 20814,
      serviceType: "تهیه نقشه UTM",
      engineerId: "eng_1",
      engineerName: "مهندس احمدی",
      description: "برداشت ملک مسکونی",
      totalAmount: 15000000,
      paidAmount: 5000000,
      estimatedDeliveryJalali: "1405/10/12",
      estimatedDeliveryEpochDay: 20820,
      status: "REQUESTED",
      lastActorName: "مدیر",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    orderRef.update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Tampering createdAt must fail
  await assertFails(
    orderRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid enum status must fail
  await assertFails(
    orderRef.update({
      status: "INVALID_STAGE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // History entry creation succeeds, update forbidden
  const histRef = orderRef.collection("history").doc("h_1");
  await assertSucceeds(
    histRef.set({
      stage: "REQUESTED",
      stageLabel: "ثبت درخواست مشتری",
      actorName: "مدیر",
      dateJalali: "1405/10/06",
      timeText: "09:30",
      note: "ثبت اولیه",
      createdAt: now,
    })
  );
  await assertFails(histRef.update({ note: "edited" }));
});

test("Future timestamp and invalid payment amount are rejected", async () => {
  const owner = testEnv.authenticatedContext(OWNER_UID).firestore();
  const future = new Date(Date.now() + 60000);
  const now = new Date(Date.now() - 2000);

  await assertFails(
    owner.collection("users").doc(OWNER_UID).collection("payments").doc("pay_1").set({
      orderId: "ord_1",
      fileNumber: "1405-001",
      clientName: "علی رضایی",
      amount: 0,
      method: "POS",
      paymentDateJalali: "1405/10/06",
      paymentEpochDay: 20814,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    owner.collection("users").doc(OWNER_UID).collection("payments").doc("pay_2").set({
      orderId: "ord_1",
      fileNumber: "1405-001",
      clientName: "علی رضایی",
      amount: 5000000,
      method: "POS",
      paymentDateJalali: "1405/10/06",
      paymentEpochDay: 20814,
      createdAt: future,
      updatedAt: future,
    })
  );
});
