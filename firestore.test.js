const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";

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

test("Unauthenticated users cannot read or write GIFTY collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("wishlist").get());
  await assertFails(db.collection("groups").get());
  await assertFails(db.collection("analytics").get());
});

test("Owner can manage private profile, cross-user PII access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice",
      email: "alice@example.com",
      preferredCurrency: "USD",
      defaultBudgetMin: 25,
      defaultBudgetMax: 100,
      themeMode: "SYSTEM",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or mutate Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      themeMode: "DARK",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Wishlist create, update notes, isolation, and forbidden @DocumentId key", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("wishlist").doc("item_1").set({
      userId: ALICE,
      title: "Ceramic Pour-Over Set",
      description: "Minimalist stoneware dripper",
      merchant: "Etsy",
      priceLabel: "Est. $48",
      priceValue: 48,
      currency: "USD",
      imageUrl: "",
      purchaseUrl: "https://www.etsy.com/search?q=ceramic+pour+over",
      availability: "Check live availability",
      category: "Home",
      occasion: "Birthday",
      recipientName: "Maya",
      priceSource: "AI_ESTIMATE",
      notes: "",
      rating: 4.8,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("wishlist").doc("item_1").update({
      notes: "Order sage glaze",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId `id` injection on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("wishlist").doc("item_bad").set({
      id: "item_bad",
      userId: ALICE,
      title: "Invalid",
      merchant: "Amazon",
      priceLabel: "$10",
      priceValue: 10,
      currency: "USD",
      purchaseUrl: "https://amazon.com",
      availability: "Available",
      category: "Home",
      priceSource: "AI_ESTIMATE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE).collection("wishlist").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("wishlist").get());
});

test("Group gifting enforces membership queries and atomic contributions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      ownerId: ALICE,
      memberUids: [ALICE],
      title: "Mom Birthday Espresso",
      recipientName: "Mom",
      occasion: "Birthday",
      giftTitle: "Compact Espresso Machine",
      giftUrl: "https://www.google.com/search?tbm=shop&q=espresso+machine",
      targetAmount: 200,
      collectedAmount: 0,
      currency: "USD",
      status: "active",
      shareCode: "GFT-AB12CD",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("groups").where("memberUids", "array-contains", ALICE).get());
  await assertFails(aliceDb.collection("groups").get());
  await assertFails(bobDb.collection("groups").doc("grp_1").get());

  // Valid contribution + group update
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").collection("contributions").doc("c1").set({
      contributorUid: ALICE,
      contributorName: "Alice",
      groupOwnerId: ALICE,
      memberUids: [ALICE],
      amount: 50,
      message: "Happy early birthday!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").update({
      collectedAmount: 50,
      status: "active",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member cannot contribute
  await assertFails(
    bobDb.collection("groups").doc("grp_1").collection("contributions").doc("c2").set({
      contributorUid: BOB,
      contributorName: "Bob",
      groupOwnerId: ALICE,
      memberUids: [BOB],
      amount: 20,
      createdAt: now,
    })
  );
});

test("Analytics requires userId filter on list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("analytics").doc("ev_1").set({
      userId: ALICE,
      eventName: "search_ai_gifts",
      screenName: "Discover",
      detail: "coffee lover",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("analytics").where("userId", "==", ALICE).get());
  await assertFails(aliceDb.collection("analytics").get());
});
