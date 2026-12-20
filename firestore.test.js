const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_003";
const ADMIN_EMAIL = "jessedbless@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write workspaces or system config", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("content").get());
  await assertFails(unauth.collection("systemConfig").doc("global").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      planTier: "STARTER",
      onboardingCompleted: false,
      aiCallsUsed: 0,
      imageCallsUsed: 0,
      monthlyAiLimit: 120,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner can create workspace profile and increment usage, but cannot escalate planTier or limit", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Bakery",
      planTier: "STARTER",
      onboardingCompleted: false,
      aiCallsUsed: 0,
      imageCallsUsed: 0,
      monthlyAiLimit: 120,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      onboardingCompleted: true,
      aiCallsUsed: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Reject planTier escalation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      planTier: "PRO",
      updatedAt: pastDate(500),
    })
  );

  // Reject monthlyAiLimit escalation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      monthlyAiLimit: 9999,
      updatedAt: pastDate(500),
    })
  );

  // Reject extra ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Cross-tenant isolation blocks Bob from reading or modifying Alice workspace", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      planTier: "STARTER",
      onboardingCompleted: true,
      aiCallsUsed: 0,
      imageCallsUsed: 0,
      monthlyAiLimit: 120,
      createdAt: ts,
      updatedAt: ts,
    });
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("content")
      .doc("post_1")
      .set({
        userId: ALICE_UID,
        title: "Secret Launch Post",
        caption: "Launching soon!",
        platform: "INSTAGRAM",
        format: "POST",
        pillar: "Launch",
        hashtags: ["#launch"],
        status: "DRAFT",
        qualityScore: 88,
        sensitiveFlag: false,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("content").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("content").doc("post_1").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Content item lifecycle enforces schema, no @DocumentId key, and terminal PUBLISHED lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Valid create
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_1").set({
      userId: ALICE_UID,
      title: "3 Tips for Fresh Sourdough",
      caption: "Start with active starter and cool proofing overnight.",
      hook: "Why does your bread turn dense?",
      platform: "INSTAGRAM",
      format: "EDUCATION",
      pillar: "Baking Education",
      hashtags: ["#sourdough", "#bakery"],
      visualPrompt: "Warm rustic loaf on slate counter",
      scriptOutline: "Hook -> 3 quick steps -> Call to save",
      status: "NEEDS_APPROVAL",
      qualityScore: 92,
      qualitySummary: "Clear, helpful, on-brand.",
      sensitiveFlag: false,
      sensitiveReason: "",
      researchBasis: "Evergreen beginner baking FAQ",
      scheduledLabel: "Tue 10:00 AM",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_future").set({
      userId: ALICE_UID,
      title: "Future Post",
      caption: "Invalid timestamp",
      platform: "TIKTOK",
      format: "POST",
      pillar: "Tips",
      hashtags: [],
      status: "DRAFT",
      qualityScore: 80,
      sensitiveFlag: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject extra `id` field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_id").set({
      id: "post_id",
      userId: ALICE_UID,
      title: "Bad ID Field",
      caption: "Has forbidden id",
      platform: "YOUTUBE",
      format: "POST",
      pillar: "Tips",
      hashtags: [],
      status: "DRAFT",
      qualityScore: 70,
      sensitiveFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner updates status to READY, then PUBLISHED
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_1").update({
      status: "READY",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_1").update({
      status: "PUBLISHED",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock rejects edits after PUBLISHED
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("content").doc("post_1").update({
      title: "Trying to alter published post",
      updatedAt: pastDate(500),
    })
  );

  // List query succeeds on own subcollection
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("content").get());
});

test("Execution logs are append-only and cannot be updated", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("logs").doc("log_1").set({
      userId: ALICE_UID,
      stepName: "Research Opportunities",
      status: "OK",
      detail: "Generated 3 fresh niche topics.",
      durationMs: 1420,
      cycleNumber: 1,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("logs").doc("log_1").update({
      detail: "Tampered log",
    })
  );
});

test("SystemConfig restricts writes to verified admin email only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastDate(5000);
  const configPayload = {
    activeTextProvider: "gemini-4-hydrogen",
    activeImageProvider: "gemini-nano-banana-2.1",
    activeResearchProvider: "gemini-4-hydrogen",
    defaultMonthlyAiLimit: 120,
    maintenanceMessage: "",
    oauthReadyPlatforms: [],
    createdAt: ts,
    updatedAt: ts,
  };

  await assertFails(alice.collection("systemConfig").doc("global").set(configPayload));
  await assertFails(spoofAdmin.collection("systemConfig").doc("global").set(configPayload));
  await assertSucceeds(realAdmin.collection("systemConfig").doc("global").set(configPayload));
  await assertSucceeds(alice.collection("systemConfig").doc("global").get());
});

test("Brand, Agent, Platforms, Memory, and Notifications succeed for owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("brand").doc("profile").set({
      userId: ALICE_UID,
      brandName: "Dawn Crumb",
      businessSummary: "Neighborhood sourdough micro-bakery.",
      niche: "Artisan baking",
      targetAudience: "Busy locals who love fresh bread",
      countryRegion: "United Kingdom",
      language: "English",
      contentGoal: "More local customers",
      contentStyle: "Warm, simple, educational",
      brandIdentity: "Friendly master baker next door",
      contentDirection: "Short baking tips and bake-day previews",
      communicationStyle: "Short sentences, encouraging tone",
      visualIdentity: "Warm amber crusts, dark linen backdrop",
      zeroFollowerStrategy: "Post 3 short educational tips weekly and invite questions.",
      contentPillars: ["Quick Tips", "Behind the Oven", "Bake Day"],
      boundaries: "No medical claims",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("agent").doc("config").set({
      userId: ALICE_UID,
      agentName: "Crumb Pilot",
      status: "ACTIVE",
      operatingMode: "ASSISTED",
      objective: "Grow local awareness with 3 helpful posts a week",
      requireSensitiveApproval: true,
      lastActivitySummary: "Brand strategy created",
      nextActivitySummary: "Ready to run first niche research cycle",
      cycleCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("platforms").doc("instagram").set({
      userId: ALICE_UID,
      platformKey: "INSTAGRAM",
      displayName: "Instagram",
      handle: "@dawncrumb",
      connectionStatus: "APPROVAL_REQUIRED",
      autoPublishEnabled: false,
      accountRequirement: "Business or Creator account linked to a Facebook Page.",
      approvalNote: "Requires Meta App Review for instagram_content_publish.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("memory").doc("mem_1").set({
      userId: ALICE_UID,
      category: "STRATEGY",
      title: "Focus on beginner tips",
      content: "Keep explanations jargon-free for new home bakers.",
      outcome: "Initial hypothesis",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Agent Activated",
      message: "Your AI helper is ready to plan content.",
      severity: "INFO",
      read: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
