const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_host_101";
const BOB_UID = "bob_guest_202";
const CAROL_UID = "carol_outsider_303";
const ROOM_CODE = "MOTT65";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(ms = 2000) {
  return new Date(Date.now() - ms);
}

function makeRoomPayload(overrides = {}) {
  const ts = nowPast(5000);
  return {
    gameId: "chinatown_1965",
    roomCode: ROOM_CODE,
    hostUid: ALICE_UID,
    memberUids: [ALICE_UID],
    roster: [
      {
        uid: ALICE_UID,
        name: "Alice",
        colorIndex: 0,
        ready: true,
      },
    ],
    status: "LOBBY",
    year: 1,
    phase: "DEAL_LOTS",
    revision: 0,
    boardState: {},
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write onlineRooms or matchHistory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload()));
  await assertFails(unauthDb.collection("onlineRooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("onlineRooms").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
});

test("Host can create lobby room; guest can inspect & join; shadow/ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create by host
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("PELL66")
      .set(makeRoomPayload({ roomCode: "PELL66", isAdmin: true }))
  );

  // Reject unknown gameId on create
  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("BADG68")
      .set(makeRoomPayload({ roomCode: "BADG68", gameId: "unregistered_game" }))
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("BAYR67")
      .set(makeRoomPayload({ roomCode: "BAYR67", createdAt: new Date(Date.now() + 60000) }))
  );

  // Bob can inspect open lobby by code and join
  await assertSucceeds(bobDb.collection("onlineRooms").doc(ROOM_CODE).get());
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(1000),
    })
  );

  // Non-host Bob cannot hijack hostUid or mutate boardState
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      hostUid: BOB_UID,
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      boardState: { hacked: true },
      updatedAt: nowPast(500),
    })
  );
});

test("Filtered onlineRooms query succeeds for member; unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );

  // Aligned Kotlin query: whereArrayContains("memberUids", uid)
  await assertSucceeds(
    aliceDb.collection("onlineRooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("onlineRooms").get());
});

test("In-progress room actions: member submits action, host processes, outsider denied, finished locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(2000),
    })
  );

  // Host starts game
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "DEAL_LOTS",
      revision: 1,
      boardState: { started: true },
      updatedAt: nowPast(1500),
    })
  );

  // Outsider Carol cannot read an IN_PROGRESS room
  await assertFails(carolDb.collection("onlineRooms").doc(ROOM_CODE).get());

  // Member Bob submits KEEP_LOTS action
  const actionRef = bobDb
    .collection("onlineRooms")
    .doc(ROOM_CODE)
    .collection("actions")
    .doc("act_1");
  await assertSucceeds(
    actionRef.set({
      roomId: ROOM_CODE,
      senderUid: BOB_UID,
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      actionType: "KEEP_LOTS",
      payload: { keptLotIds: [1, 2, 3] },
      processed: false,
      createdAt: nowPast(1000),
      updatedAt: nowPast(1000),
    })
  );

  // Outsider Carol cannot submit an action or list actions
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("actions")
      .doc("act_evil")
      .set({
        roomId: ROOM_CODE,
        senderUid: CAROL_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
        actionType: "KEEP_LOTS",
        payload: {},
        processed: false,
        createdAt: nowPast(1000),
        updatedAt: nowPast(1000),
      })
  );

  // Host lists actions with aligned query & marks processed
  await assertSucceeds(
    aliceDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("actions")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("actions")
      .doc("act_1")
      .update({
        processed: true,
        updatedAt: nowPast(500),
      })
  );

  // Host marks match FINISHED -> terminal state lock rejects further updates
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "FINISHED",
      year: 6,
      phase: "GAME_OVER",
      revision: 2,
      boardState: { done: true },
      updatedAt: nowPast(400),
    })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      revision: 3,
      updatedAt: nowPast(200),
    })
  );
});

test("User matchHistory enforces per-user isolation and valid schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1").set({
      gameId: "chinatown_1965",
      mode: "ONLINE",
      playerName: "Alice",
      winnerName: "Alice",
      finalCash: 1240000,
      rank: 1,
      playerCount: 4,
      completedBusinesses: 3,
      createdAt: nowPast(1000),
    })
  );

  // Reject unknown gameId on matchHistory
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_bad").set({
      gameId: "invalid_game",
      mode: "ONLINE",
      playerName: "Alice",
      winnerName: "Alice",
      finalCash: 100000,
      rank: 1,
      playerCount: 3,
      completedBusinesses: 1,
      createdAt: nowPast(1000),
    })
  );

  // Owner can list their own matchHistory
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("match_1").get()
  );
});
