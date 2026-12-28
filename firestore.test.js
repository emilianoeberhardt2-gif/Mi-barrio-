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
const ADMIN_EMAIL = "emilianoeberhardt2@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => { if (testEnv) await testEnv.cleanup(); });
beforeEach(async () => { if (testEnv) await testEnv.clearFirestore(); });

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("reports").where("moderationStatus", "==", "APPROVED").get());
  await assertFails(db.collection("alerts").where("moderationStatus", "==", "APPROVED").get());
});

test("User profile isolation and partial update", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Lucia",
    cityId: "cordoba_capital",
    cityName: "Córdoba Capital",
    neighborhood: "Nueva Córdoba",
    radiusKm: 5,
    alertElectricity: true,
    alertWater: true,
    darkMode: "SYSTEM",
    createdAt: now,
    updatedAt: now,
  }));

  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    neighborhood: "General Paz",
    radiusKm: 8,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Neighbor reports: approved list, confirmation, and non-owner denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("reports").doc("rep_1").set({
    userId: ALICE_UID,
    authorName: "Lucia",
    cityId: "cordoba_capital",
    neighborhood: "Centro",
    category: "LIGHTING",
    title: "Luminaria apagada",
    description: "No funciona el poste en esquina Colón y General Paz.",
    approxLocation: "Av. Colón 300",
    lat: -31.412,
    lng: -64.185,
    status: "REPORTED",
    moderationStatus: "APPROVED",
    moderationCategory: "NONE",
    moderationReason: "Reporte comunitario válido",
    moderationRisk: "LOW",
    moderationAction: "APPROVE",
    confirmationsCount: 0,
    disputesCount: 0,
    confirmedBy: [],
    disputedBy: [],
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(bob.collection("reports").where("moderationStatus", "==", "APPROVED").get());
  await assertSucceeds(bob.collection("reports").doc("rep_1").update({
    confirmationsCount: 1,
    confirmedBy: [BOB_UID],
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bob.collection("reports").doc("rep_1").update({
    title: "Hack",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bob.collection("reports").doc("rep_2").set({
    id: "rep_2",
    userId: BOB_UID,
    authorName: "Bob",
    cityId: "cordoba_capital",
    neighborhood: "Centro",
    category: "OTHER",
    title: "Con campo id",
    description: "Debe ser rechazado por @DocumentId",
    approxLocation: "Centro",
    lat: -31.41,
    lng: -64.18,
    status: "REPORTED",
    moderationStatus: "APPROVED",
    confirmationsCount: 0,
    disputesCount: 0,
    confirmedBy: [],
    disputedBy: [],
    createdAt: now,
    updatedAt: now,
  }));
});

test("Service alerts: only verified admin can publish OFFICIAL alerts", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdmin = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const realAdmin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 3000);
  const payload = {
    userId: ALICE_UID,
    cityId: "cordoba_capital",
    serviceType: "WATER",
    title: "Corte programado",
    zone: "Alta Córdoba",
    description: "Trabajos de mantenimiento en red troncal.",
    estimatedDuration: "4 horas",
    sourceType: "OFFICIAL",
    sourceName: "Aguas Cordobesas",
    lat: -31.39,
    lng: -64.18,
    resolved: false,
    moderationStatus: "APPROVED",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(alice.collection("alerts").doc("al_1").set(payload));
  await assertFails(spoofedAdmin.collection("alerts").doc("al_2").set({ ...payload, userId: "spoof_1" }));
  await assertSucceeds(realAdmin.collection("alerts").doc("al_3").set({ ...payload, userId: "admin_1" }));
});

test("Events require PENDING_REVIEW for regular users and support admin approval", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(alice.collection("events").doc("ev_bad").set({
    userId: ALICE_UID,
    authorName: "Lucia",
    cityId: "cordoba_capital",
    title: "Feria vecinal",
    description: "Feria de emprendedores locales.",
    category: "FAIR",
    dateLabel: "Sábado 10",
    timeLabel: "16:00",
    locationName: "Plaza España",
    organizer: "Vecinos",
    sourceName: "Sugerencia vecinal",
    verificationStatus: "OFFICIAL",
    moderationStatus: "APPROVED",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(alice.collection("events").doc("ev_ok").set({
    userId: ALICE_UID,
    authorName: "Lucia",
    cityId: "cordoba_capital",
    title: "Feria vecinal",
    description: "Feria de emprendedores locales.",
    category: "FAIR",
    dateLabel: "Sábado 10",
    timeLabel: "16:00",
    locationName: "Plaza España",
    organizer: "Vecinos",
    sourceName: "Sugerencia vecinal",
    verificationStatus: "PENDING",
    moderationStatus: "PENDING_REVIEW",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(admin.collection("events").doc("ev_ok").update({
    moderationStatus: "APPROVED",
    verificationStatus: "COMMUNITY",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Private contact requests isolate sender and recipient", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(alice.collection("contact_requests").doc("msg_1").set({
    senderId: ALICE_UID,
    senderName: "Lucia",
    recipientId: BOB_UID,
    targetType: "LOST_PET",
    targetId: "pet_1",
    targetTitle: "Toby",
    message: "Creo que vi a tu perro cerca del parque.",
    createdAt: now,
  }));

  await assertSucceeds(bob.collection("contact_requests").doc("msg_1").get());
  await assertFails(charlie.collection("contact_requests").doc("msg_1").get());
});
