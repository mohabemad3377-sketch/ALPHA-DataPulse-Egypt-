const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";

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

test("Unauthenticated requests are denied across profiles, certificates, orders, and activities", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("certificates").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("orders").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("activities").get());

  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      preferredLang: "AR",
      vipAccent: "CYAN",
      lastActiveCairo: "2026-12-19 15:00:00",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner can create and partially update UserProfile while spoofing and future timestamps fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AboYoussef Operator",
      email: "operator@alphadatapulse.eg",
      preferredLang: "AR",
      vipAccent: "GOLD",
      lastActiveCairo: "2026-12-19 15:00:00",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed keys
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLang: "EN",
      vipAccent: "CYAN",
      lastActiveCairo: "2026-12-19 15:05:00",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      preferredLang: "EN",
      vipAccent: "CYAN",
      lastActiveCairo: "2026-12-19 15:00:00",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );
});

test("Owner certificates subcollection create, list, partial update, shadow field & cross-user guards", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const certRef = alice.collection("users").doc(ALICE_UID).collection("certificates").doc("ADP-EG-77001");

  await assertSucceeds(
    certRef.set({
      userId: ALICE_UID,
      certificateCode: "ADP-EG-77001",
      projectTitle: "Dopamine Genesis Portal",
      ownerName: "AboYoussefJokerEgypt 7.7",
      category: "Website",
      resourceUrl: "https://alphadatapulse.eg",
      notes: "Verified genesis build",
      cairoTime: "2026-12-19 15:00:00",
      utcTime: "2026-12-19T13:00:00Z",
      epochMillis: 1766149200000,
      sha256Hash: "abcdef0123456789abcdef0123456789abcdef0123456789abcdef0123456789",
      brandSignature: "AboYoussefJokerEgypt 7.7",
      platformName: "ALPHA DATAPULSE EGYPT HOSTING",
      signingAlgorithm: "SHA-256 + PQC-WOTS512",
      pqcPublicKey: "a".repeat(128),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Scoped list query succeeds on user subcollection
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("certificates").get());

  // Allowed mutable partial update succeeds
  await assertSucceeds(
    certRef.update({
      notes: "Updated verification notes",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification or @DocumentId 'id' injection
  await assertFails(
    certRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("certificates").doc("ADP-EG-77002").set({
      id: "ADP-EG-77002",
      userId: ALICE_UID,
      certificateCode: "ADP-EG-77002",
      projectTitle: "Injected",
      ownerName: "Owner",
      category: "Web",
      cairoTime: "2026-12-19 15:00:00",
      utcTime: "2026-12-19T13:00:00Z",
      epochMillis: 1766149200000,
      sha256Hash: "abcdef0123456789",
      brandSignature: "AboYoussefJokerEgypt 7.7",
      platformName: "ALPHA DATAPULSE",
      signingAlgorithm: "SHA-256",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field
  await assertFails(
    certRef.update({
      isVerifiedAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("certificates").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("certificates").doc("ADP-EG-77001").delete());
});

test("Owner orders & immutable activities subcollections enforce schema and ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  const orderRef = alice.collection("users").doc(ALICE_UID).collection("orders").doc("ORD-770123");
  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderRef: "ORD-770123",
      planId: "ent_international_flagship",
      planTitle: "Dopamine International Sovereign Flagship",
      segmentLabel: "Global Enterprises",
      clientName: "Nile Bank Enterprise",
      domainOrProject: "bank.alphadatapulse.eg",
      regionCode: "EG-CAI-01",
      billingCycle: "Annual",
      totalPriceUsd: 3490,
      cairoTime: "2026-12-19 15:00:00",
      utcTime: "2026-12-19T13:00:00Z",
      epochMillis: 1766149200000,
      sha256Seal: "1234567890abcdef",
      signingAlgorithm: "SHA-256 + PQC-WOTS512",
      pqcSeal: "b".repeat(128),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Activities: create + list succeed, update is forbidden (immutable audit log)
  const actRef = alice.collection("users").doc(ALICE_UID).collection("activities").doc("act_login_01");
  await assertSucceeds(
    actRef.set({
      userId: ALICE_UID,
      actionType: "AUTH_LOGIN",
      title: "Google Sign-In Verified",
      detail: "Authenticated session via Credential Manager",
      surface: "APP",
      status: "OK",
      cairoTime: "2026-12-19 15:00:00",
      utcTime: "2026-12-19T13:00:00Z",
      createdAt: past,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("activities").get());
  await assertFails(actRef.update({ status: "FAIL" }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("activities").get());
});

test("Member KYC applications enforce PENDING creation, immutable identity digests, and terminal approval lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 4000);

  const kycRef = alice.collection("users").doc(ALICE_UID).collection("member_applications").doc("MEM-EG-77001");

  // Unauthenticated reads & writes fail
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("member_applications").get());

  // Creating pre-approved status directly is rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("member_applications").doc("MEM-EG-77099").set({
      userId: ALICE_UID,
      applicationCode: "MEM-EG-77099",
      fullName: "Bypass Attempt",
      nationalIdNumber: "29901011234567",
      email: "bypass@alphadatapulse.eg",
      phone: "+201000000000",
      organizationOrRole: "CTO",
      requestedTier: "Enterprise Flagship",
      frontIdPhotoSha256: "f".repeat(64),
      backIdPhotoSha256: "b".repeat(64),
      idMediaSha256: "c".repeat(64),
      approvalStatus: "APPROVED",
      cairoTime: "2026-12-26 16:00:00",
      utcTime: "2026-12-26T14:00:00Z",
      epochMillis: 1766757600000,
      sha256Seal: "d".repeat(64),
      signingAlgorithm: "SHA-256 + PQC-WOTS512",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid PENDING member KYC submission succeeds
  await assertSucceeds(
    kycRef.set({
      userId: ALICE_UID,
      applicationCode: "MEM-EG-77001",
      fullName: "Youssef Sovereign Member",
      nationalIdNumber: "29805051234567",
      email: "youssef@alphadatapulse.eg",
      phone: "+201000000001",
      organizationOrRole: "Cloud Architect",
      requestedTier: "Enterprise Flagship",
      notes: "Priority deployment onboarding",
      frontIdPhotoSha256: "a".repeat(64),
      backIdPhotoSha256: "b".repeat(64),
      idMediaSha256: "c".repeat(64),
      approvalStatus: "PENDING",
      cairoTime: "2026-12-26 16:00:00",
      utcTime: "2026-12-26T14:00:00Z",
      epochMillis: 1766757600000,
      sha256Seal: "d".repeat(64),
      signingAlgorithm: "SHA-256 + PQC-WOTS512",
      pqcPublicKey: "e".repeat(128),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Tampering with immutable nationalIdNumber or idMediaSha256 during review fails
  await assertFails(
    kycRef.update({
      nationalIdNumber: "99999999999999",
      approvalStatus: "APPROVED",
      reviewerSignature: "AboYoussefJokerEgypt 7.7",
      reviewedAtCairo: "2026-12-26 16:05:00",
      reviewedAtUtc: "2026-12-26T14:05:00Z",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Developer review: PENDING -> UNDER_REVIEW -> APPROVED succeeds
  await assertSucceeds(
    kycRef.update({
      approvalStatus: "UNDER_REVIEW",
      reviewerSignature: "AboYoussefJokerEgypt 7.7",
      reviewerNote: "Checking National ID watermark",
      reviewedAtCairo: "2026-12-26 16:04:00",
      reviewedAtUtc: "2026-12-26T14:04:00Z",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    kycRef.update({
      approvalStatus: "APPROVED",
      reviewerSignature: "AboYoussefJokerEgypt 7.7",
      reviewerNote: "KYC verified cleanly",
      reviewedAtCairo: "2026-12-26 16:06:00",
      reviewedAtUtc: "2026-12-26T14:06:00Z",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal State Lock: cannot modify status once APPROVED
  await assertFails(
    kycRef.update({
      approvalStatus: "REJECTED",
      reviewerSignature: "Attacker",
      reviewedAtCairo: "2026-12-26 16:07:00",
      reviewedAtUtc: "2026-12-26T14:07:00Z",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("member_applications").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("member_applications").doc("MEM-EG-77001").delete());
});

