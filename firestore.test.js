const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jp_1";
const BOB_UID = "bob_jp_2";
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

function sampleDeck(uid, ts) {
  return {
    userId: uid,
    name: "Хирагана",
    nameEn: "Hiragana",
    nameJa: "ひらがな",
    description: "Базовая азбука",
    descriptionEn: "Basic syllabary",
    descriptionJa: "基本的なひらがな",
    kanjiBadge: "あ",
    accentTag: "VERMILION",
    newCardsPerDay: 15,
    maxReviewsPerDay: 100,
    deleted: false,
    clientCreatedAt: 1700000000000,
    clientUpdatedAt: 1700000005000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleCard(uid, deckId, ts) {
  return {
    userId: uid,
    deckId,
    front: "日本語[にほんご]",
    reading: "にほんご",
    romaji: "nihongo",
    meaningRu: "японский язык",
    meaningEn: "Japanese language",
    exampleJp: "日本語を勉強しています。",
    exampleTranslationRu: "Я изучаю японский язык.",
    exampleTranslationEn: "I study Japanese.",
    notes: "",
    tags: "jlpt-n5",
    cardState: "NEW",
    dueAtMillis: 1700000000000,
    intervalDays: 0,
    reps: 0,
    lapses: 0,
    easeFactor: 2.5,
    learningStep: 0,
    stability: 0,
    difficulty: 0,
    lastReviewAtMillis: 0,
    suspended: false,
    deleted: false,
    clientCreatedAt: 1700000000000,
    clientUpdatedAt: 1700000005000,
    createdAt: ts,
    updatedAt: ts,
  };
}

function sampleLog(uid, cardId, deckId, ts) {
  return {
    userId: uid,
    cardId,
    deckId,
    rating: 3,
    schedulerUsed: "FSRS_V5",
    previousState: "NEW",
    newState: "LEARNING",
    scheduledDays: 0.0069,
    elapsedDays: 0,
    reviewDurationMs: 2400,
    reviewedAtMillis: 1700000010000,
    createdAt: ts,
  };
}

test("Unauthenticated user denied on all user subcollections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/decks`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/decks`).doc("d1").set(sampleDeck(ALICE_UID, ts)));
  await assertFails(unauth.collection(`users/${ALICE_UID}/cards`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/reviewLogs`).get());
});

test("Cross-user read/write isolation enforced", async () => {
  const ts = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${BOB_UID}/decks`).doc("deck-bob").set(sampleDeck(BOB_UID, ts));
    await ctx.firestore().collection(`users/${BOB_UID}/cards`).doc("card-bob").set(sampleCard(BOB_UID, "deck-bob", ts));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection(`users/${BOB_UID}/decks`).get());
  await assertFails(alice.collection(`users/${BOB_UID}/decks`).doc("deck-bob").get());
  await assertFails(alice.collection(`users/${BOB_UID}/cards`).doc("card-bob").update({ front: "hacked", updatedAt: ts, clientUpdatedAt: 1700000099999 }));
});

test("Owner can list empty subcollections, create valid deck/card/log, and update", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const laterTs = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection(`users/${ALICE_UID}/decks`).get());
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/cards`).get());
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/reviewLogs`).get());

  await assertSucceeds(alice.collection(`users/${ALICE_UID}/decks`).doc("deck-1").set(sampleDeck(ALICE_UID, ts)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/cards`).doc("card-1").set(sampleCard(ALICE_UID, "deck-1", ts)));
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/reviewLogs`).doc("log-1").set(sampleLog(ALICE_UID, "card-1", "deck-1", ts)));

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/cards`).doc("card-1").update({
      reps: 1,
      cardState: "LEARNING",
      stability: 3.17,
      difficulty: 5.2,
      clientUpdatedAt: 1700000099000,
      updatedAt: laterTs,
    })
  );

  // Reject ghost field, future timestamp, and immutable reviewLog update
  await assertFails(alice.collection(`users/${ALICE_UID}/decks`).doc("deck-bad").set({ ...sampleDeck(ALICE_UID, ts), isAdmin: true }));
  await assertFails(alice.collection(`users/${ALICE_UID}/decks`).doc("deck-future").set(sampleDeck(ALICE_UID, new Date(Date.now() + 60000))));
  await assertFails(alice.collection(`users/${ALICE_UID}/reviewLogs`).doc("log-1").update({ rating: 4 }));
  await assertFails(alice.collection(`users/${ALICE_UID}/cards`).doc("card-1").update({ clientCreatedAt: 123, updatedAt: laterTs }));
});
