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
const CHARLIE_UID = "charlie_uid_003";
const ALICE_GAME_UID = "SRALICE101";
const BOB_GAME_UID = "SRBOB20202";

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

function validUserPayload(uid, gameUid, name, ts) {
  return {
    userId: uid,
    gameUid,
    displayName: name,
    selectedCharacter: "MADARA_UCHIHA",
    highScore: 1200,
    totalCoins: 55,
    totalRuns: 3,
    wins: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDirectoryPayload(uid, gameUid, name, ts) {
  return {
    userId: uid,
    gameUid,
    displayName: name,
    selectedCharacter: "GOJO",
    highScore: 2400,
    status: "ONLINE",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("playerDirectory").doc(ALICE_GAME_UID).get());
  await assertFails(unauthDb.collection("friendRequests").get());
  await assertFails(unauthDb.collection("matches").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_GAME_UID, "Alice", ts))
  );
});

test("User profiles enforce strict ownership, no list scraping, and immutable gameUid/createdAt", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ALICE_GAME_UID, "Alice", ts))
  );

  // Partial update allowed on mutable keys
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      highScore: 5000,
      selectedCharacter: "ITACHI_UCHIHA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable gameUid / createdAt / Ghost field blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gameUid: "SRHACK9999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/list/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ highScore: 99999, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Player directory supports exact Game UID lookup without list scraping or spoofing", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    bobDb.collection("playerDirectory").doc(BOB_GAME_UID).set(validDirectoryPayload(BOB_UID, BOB_GAME_UID, "Bob", ts))
  );

  // Signed-in player can look up exact Game UID, cannot list all players
  await assertSucceeds(aliceDb.collection("playerDirectory").doc(BOB_GAME_UID).get());
  await assertFails(aliceDb.collection("playerDirectory").get());

  // Cannot hijack someone else's directory entry
  await assertFails(
    aliceDb.collection("playerDirectory").doc(BOB_GAME_UID).update({
      status: "OFFLINE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Friend requests validate target directory UID, enforce participant scoping, and lock terminal status", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    bobDb.collection("playerDirectory").doc(BOB_GAME_UID).set(validDirectoryPayload(BOB_UID, BOB_GAME_UID, "Bob", ts))
  );

  const reqId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friendRequests").doc(reqId).set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      fromGameUid: ALICE_GAME_UID,
      toGameUid: BOB_GAME_UID,
      fromName: "Alice",
      toName: "Bob",
      participants: [ALICE_UID, BOB_UID],
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scoped list query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("friendRequests").where("participants", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("friendRequests").get());

  // Sender cannot self-accept; Charlie cannot read or accept
  await assertFails(
    aliceDb.collection("friendRequests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(charlieDb.collection("friendRequests").doc(reqId).get());

  // Recipient Bob accepts
  await assertSucceeds(
    bobDb.collection("friendRequests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock prevents modifying after ACCEPTED
  await assertFails(
    bobDb.collection("friendRequests").doc(reqId).update({
      status: "DECLINED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("2-Player Online Matches isolate host vs guest updates and lock after FINISHED", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const matchId = "match_001";
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).set({
      hostUid: ALICE_UID,
      guestUid: BOB_UID,
      hostName: "Alice",
      guestName: "Bob",
      participants: [ALICE_UID, BOB_UID],
      status: "WAITING",
      seed: 123456,
      hostCharacter: "KAKASHI",
      guestCharacter: "GOJO",
      hostLane: 0,
      hostY: 0.0,
      hostScore: 0,
      hostDistance: 0,
      hostCoins: 0,
      hostAnim: "RUNNING",
      hostAlive: true,
      guestLane: 0,
      guestY: 0.0,
      guestScore: 0,
      guestDistance: 0,
      guestCoins: 0,
      guestAnim: "RUNNING",
      guestAlive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scoped list works, unfiltered fails for non-participant Charlie, Charlie doc get denied
  await assertSucceeds(bobDb.collection("matches").where("participants", "array-contains", BOB_UID).get());
  await assertFails(charlieDb.collection("matches").get());
  await assertFails(charlieDb.collection("matches").doc(matchId).get());

  // Guest accepts WAITING -> RACING
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).update({
      status: "RACING",
      guestCharacter: "ITACHI_UCHIHA",
      guestName: "Bob",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Host updates host tick; Host cannot tamper with guestScore
  await assertSucceeds(
    aliceDb.collection("matches").doc(matchId).update({
      hostLane: -1,
      hostY: 1.4,
      hostScore: 450,
      hostDistance: 210,
      hostCoins: 18,
      hostAnim: "JUMPING",
      hostAlive: true,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertFails(
    aliceDb.collection("matches").doc(matchId).update({
      guestScore: 999,
      updatedAt: new Date(Date.now() - 1200),
    })
  );

  // Guest finishes match
  await assertSucceeds(
    bobDb.collection("matches").doc(matchId).update({
      guestLane: 1,
      guestY: 0.0,
      guestScore: 600,
      guestDistance: 260,
      guestCoins: 24,
      guestAnim: "FALLING_CAUGHT",
      guestAlive: false,
      status: "FINISHED",
      winnerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock blocks post-FINISH edits
  await assertFails(
    aliceDb.collection("matches").doc(matchId).update({
      hostScore: 999999,
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
