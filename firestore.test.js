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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDeckPayload(uid, overrides = {}) {
  const pastTime = new Date(Date.now() - 10000);
  return {
    userId: uid,
    title: "Solstice Brew Launch",
    brandName: "Solstice Coffee",
    productBrief: "Cold-pressed espresso cans for creators on the move.",
    platform: "PITCH_DECK",
    tone: "BOLD",
    themeId: "OBSIDIAN_CORAL",
    tagline: "Fuel the next breakthrough.",
    slides: [
      {
        layout: "HERO",
        kicker: "LAUNCH CAMPAIGN",
        headline: "Espresso, Unleashed.",
        subheadline: "Smooth cold-pressed energy in a pocket-ready matte can.",
        bullets: ["Zero refined sugar", "200mg natural caffeine"],
        cta: "Shop the Drop",
        visualPrompt: "Matte black espresso can on warm travertine stone podium with coral rim light.",
        speakerNote: "Open with the energy problem creators face at 2 PM.",
      },
      {
        layout: "CTA",
        kicker: "LIMITED OFFER",
        headline: "First 6-Pack 25% Off",
        subheadline: "Use code LAUNCH25 before Sunday midnight.",
        bullets: [],
        cta: "Claim Offer",
        visualPrompt: "Six minimalist cans in a neat geometric grid on cream paper.",
        speakerNote: "Pause here and emphasize the weekend scarcity.",
      },
    ],
    createdAt: pastTime,
    updatedAt: pastTime,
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

test("Unauthenticated user cannot read or write decks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("decks").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("decks")
      .doc("deck_1")
      .set(validDeckPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, list, read, update, and delete own deck", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const decksRef = aliceDb.collection("users").doc(ALICE_UID).collection("decks");

  // Empty subcollection list must succeed
  await assertSucceeds(decksRef.orderBy("updatedAt", "desc").get());

  // Create matching Kotlin repository map (no @DocumentId `id` field)
  await assertSucceeds(decksRef.doc("deck_1").set(validDeckPayload(ALICE_UID)));

  // Read & list
  await assertSucceeds(decksRef.doc("deck_1").get());
  await assertSucceeds(decksRef.orderBy("updatedAt", "desc").get());

  // Partial update: themeId + slides + updatedAt (preserving createdAt and userId)
  await assertSucceeds(
    decksRef.doc("deck_1").update({
      themeId: "COBALT_STUDIO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Update title, tagline, slides
  await assertSucceeds(
    decksRef.doc("deck_1").update({
      title: "Solstice Summer Drop",
      tagline: "Cold energy. Zero crash.",
      slides: validDeckPayload(ALICE_UID).slides,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete
  await assertSucceeds(decksRef.doc("deck_1").delete());
});

test("Rejects @DocumentId id key, ghost fields, invalid enums, oversized data, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const decksRef = aliceDb.collection("users").doc(ALICE_UID).collection("decks");

  // Forbidden `id` field in payload
  await assertFails(
    decksRef.doc("deck_id_test").set(validDeckPayload(ALICE_UID, { id: "deck_id_test" }))
  );

  // Shadow/ghost field injection
  await assertFails(
    decksRef.doc("deck_ghost").set(validDeckPayload(ALICE_UID, { isAdmin: true }))
  );

  // Invalid enum values
  await assertFails(
    decksRef.doc("deck_enum").set(validDeckPayload(ALICE_UID, { platform: "TIKTOK_INVALID" }))
  );
  await assertFails(
    decksRef.doc("deck_tone").set(validDeckPayload(ALICE_UID, { tone: "lowercase_bold" }))
  );

  // Empty slides rejected
  await assertFails(
    decksRef.doc("deck_empty").set(validDeckPayload(ALICE_UID, { slides: [] }))
  );

  // Future timestamp rejected
  await assertFails(
    decksRef
      .doc("deck_future")
      .set(validDeckPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Oversized title rejected
  await assertFails(
    decksRef.doc("deck_long").set(validDeckPayload(ALICE_UID, { title: "A".repeat(121) }))
  );
});

test("Rejects immutable field changes and invalid updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const deckRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("decks")
    .doc("deck_1");

  await assertSucceeds(deckRef.set(validDeckPayload(ALICE_UID)));

  // Cannot mutate createdAt
  await assertFails(
    deckRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cannot spoof userId
  await assertFails(
    deckRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cannot value-poison allowlisted field
  await assertFails(
    deckRef.update({
      title: "",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cannot inject ghost field on update
  await assertFails(
    deckRef.update({
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation: Alice cannot access or mutate Bob's decks", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("decks")
      .doc("bob_deck")
      .set(validDeckPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDecks = aliceDb.collection("users").doc(BOB_UID).collection("decks");

  await assertFails(bobDecks.get());
  await assertFails(bobDecks.doc("bob_deck").get());
  await assertFails(
    bobDecks.doc("bob_deck").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDecks.doc("bob_deck").delete());
});
