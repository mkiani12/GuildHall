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

test("playerProfiles: owner writes presence, friendCode immutable, bounded query succeeds, unbounded fails", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceProfile = {
    uid: ALICE_UID,
    friendCode: "ALC101",
    displayName: "Alice",
    avatarId: 4,
    online: true,
    statusText: "In GuildHall",
    activeGameId: "",
    lastSeenAt: nowPast(2000),
    updatedAt: nowPast(2000),
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("playerProfiles").doc(ALICE_UID).set(aliceProfile));
  await assertFails(unauthDb.collection("playerProfiles").doc(ALICE_UID).get());

  // Owner creates profile
  await assertSucceeds(aliceDb.collection("playerProfiles").doc(ALICE_UID).set(aliceProfile));

  // Bob cannot overwrite Alice's profile
  await assertFails(
    bobDb.collection("playerProfiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: nowPast(1000),
    })
  );

  // Alice can update online presence & displayName
  await assertSucceeds(
    aliceDb.collection("playerProfiles").doc(ALICE_UID).update({
      online: false,
      statusText: "Playing Chinatown",
      activeGameId: "chinatown_1965",
      lastSeenAt: nowPast(1000),
      updatedAt: nowPast(1000),
    })
  );

  // Alice cannot mutate friendCode once created
  await assertFails(
    aliceDb.collection("playerProfiles").doc(ALICE_UID).update({
      friendCode: "NEW999",
      updatedAt: nowPast(500),
    })
  );

  // Bounded query by friendCode succeeds; unbounded query fails
  await assertSucceeds(
    bobDb.collection("playerProfiles").where("friendCode", "==", "ALC101").limit(1).get()
  );
  await assertFails(bobDb.collection("playerProfiles").get());
});

test("friendships: requester creates PENDING, recipient accepts, requester cannot self-accept, outsider denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const pairId = `${ALICE_UID}_${BOB_UID}`;
  const reqPayload = {
    memberUids: [ALICE_UID, BOB_UID],
    requesterUid: ALICE_UID,
    recipientUid: BOB_UID,
    requesterName: "Alice",
    requesterAvatarId: 4,
    recipientName: "Bob",
    recipientAvatarId: 9,
    status: "PENDING",
    createdAt: nowPast(3000),
    updatedAt: nowPast(3000),
  };

  // Alice sends PENDING friend request to Bob
  await assertSucceeds(aliceDb.collection("friendships").doc(pairId).set(reqPayload));

  // Alice cannot create an already-ACCEPTED friendship
  await assertFails(
    aliceDb.collection("friendships").doc(`${ALICE_UID}_${CAROL_UID}`).set({
      ...reqPayload,
      memberUids: [ALICE_UID, CAROL_UID],
      recipientUid: CAROL_UID,
      status: "ACCEPTED",
    })
  );

  // Alice cannot self-accept her own request
  await assertFails(
    aliceDb.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      updatedAt: nowPast(1000),
    })
  );

  // Outsider Carol cannot read or list friendships
  await assertFails(carolDb.collection("friendships").doc(pairId).get());
  await assertFails(carolDb.collection("friendships").get());

  // Aligned member query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("friendships").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Recipient Bob accepts request
  await assertSucceeds(
    bobDb.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      recipientName: "Bob Guild",
      recipientAvatarId: 12,
      updatedAt: nowPast(1000),
    })
  );

  // Either friend can remove the friendship
  await assertSucceeds(aliceDb.collection("friendships").doc(pairId).delete());
});

test("roomInvites: sender invites friend, recipient accepts/declines, outsider denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const invitePayload = {
    senderUid: ALICE_UID,
    senderName: "Alice",
    senderAvatarId: 4,
    recipientUid: BOB_UID,
    participantUids: [ALICE_UID, BOB_UID],
    roomCode: ROOM_CODE,
    gameId: "chinatown_1965",
    status: "PENDING",
    createdAt: nowPast(2000),
    updatedAt: nowPast(2000),
  };

  // Alice invites Bob to room MOTT65
  await assertSucceeds(aliceDb.collection("roomInvites").doc("inv_1").set(invitePayload));

  // Reject invalid gameId
  await assertFails(
    aliceDb.collection("roomInvites").doc("inv_bad").set({
      ...invitePayload,
      gameId: "unknown_game",
    })
  );

  // Outsider Carol cannot read or update invite
  await assertFails(carolDb.collection("roomInvites").doc("inv_1").get());
  await assertFails(carolDb.collection("roomInvites").get());

  // Sender Alice cannot mark invite ACCEPTED
  await assertFails(
    aliceDb.collection("roomInvites").doc("inv_1").update({
      status: "ACCEPTED",
      updatedAt: nowPast(500),
    })
  );

  // Recipient Bob lists with aligned participantUids query and accepts
  await assertSucceeds(
    bobDb.collection("roomInvites").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("roomInvites").doc("inv_1").update({
      status: "ACCEPTED",
      updatedAt: nowPast(500),
    })
  );

  // Once ACCEPTED, cannot be mutated again
  await assertFails(
    bobDb.collection("roomInvites").doc("inv_1").update({
      status: "DECLINED",
      updatedAt: nowPast(200),
    })
  );
});

test("room messages: seated members send & read bounded chat, immutable, outsider & spoofing denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Alice creates lobby and Bob joins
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
      updatedAt: nowPast(1500),
    })
  );

  const msgRefAlice = aliceDb
    .collection("onlineRooms")
    .doc(ROOM_CODE)
    .collection("messages")
    .doc("msg_1");

  // Alice sends a valid chat message
  await assertSucceeds(
    msgRefAlice.set({
      roomId: ROOM_CODE,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderAvatarId: 4,
      text: "Welcome to Chinatown! Ready to deal?",
      createdAt: nowPast(1000),
    })
  );

  // Bob can send a reply and read bounded room chat (matching Kotlin query: orderBy createdAt desc limit 80)
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("messages")
      .doc("msg_2")
      .set({
        roomId: ROOM_CODE,
        senderUid: BOB_UID,
        senderName: "Bob",
        senderAvatarId: 9,
        text: "Let's go!",
        createdAt: nowPast(500),
      })
  );
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("messages")
      .orderBy("createdAt", "desc")
      .limit(80)
      .get()
  );

  // Unbounded list query without limit <= 100 must fail
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).collection("messages").get()
  );

  // Messages are immutable (cannot edit)
  await assertFails(
    msgRefAlice.update({
      text: "Edited message",
    })
  );

  // Empty text rejected
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("messages")
      .doc("msg_empty")
      .set({
        roomId: ROOM_CODE,
        senderUid: BOB_UID,
        senderName: "Bob",
        senderAvatarId: 9,
        text: "",
        createdAt: nowPast(200),
      })
  );

  // Spoofing another senderUid rejected
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("messages")
      .doc("msg_spoof")
      .set({
        roomId: ROOM_CODE,
        senderUid: ALICE_UID,
        senderName: "Alice",
        senderAvatarId: 4,
        text: "Fake Alice",
        createdAt: nowPast(200),
      })
  );

  // Unauthenticated and outsider Carol cannot read or write room chat
  await assertFails(
    unauthDb.collection("onlineRooms").doc(ROOM_CODE).collection("messages").limit(20).get()
  );
  await assertFails(
    carolDb.collection("onlineRooms").doc(ROOM_CODE).collection("messages").limit(20).get()
  );
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("messages")
      .doc("msg_carol")
      .set({
        roomId: ROOM_CODE,
        senderUid: CAROL_UID,
        senderName: "Carol",
        senderAvatarId: 1,
        text: "Intruder!",
        createdAt: nowPast(200),
      })
  );

  // Bob cannot delete Alice's message, but Alice (author/host) can
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).collection("messages").doc("msg_1").delete()
  );
  await assertSucceeds(msgRefAlice.delete());
});

test("dailyMissions: owner creates & updates progress/coins, createdAt immutable, cross-user & unauth denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const createdTs = nowPast(4000);
  const initialPayload = {
    userId: ALICE_UID,
    dayKey: "2026-11-29",
    rerollCount: 0,
    missions: [
      {
        templateId: "gh_play_any_game",
        gameId: "all_games",
        objectiveType: "PLAY_MATCH",
        target: 1,
        coinReward: 85,
        progress: 0,
        claimed: false,
      },
      {
        templateId: "ct_build_4_shops",
        gameId: "chinatown_1965",
        objectiveType: "BUILD_SHOPS",
        target: 4,
        coinReward: 70,
        progress: 2,
        claimed: false,
      },
      {
        templateId: "ct_win_1_match",
        gameId: "chinatown_1965",
        objectiveType: "WIN_MATCH",
        target: 1,
        coinReward: 160,
        progress: 0,
        claimed: false,
      },
    ],
    guildCoins: 150,
    totalMissionsCompleted: 2,
    dailyBonusClaimed: false,
    streakDays: 1,
    lastCompletedDayKey: "2026-11-28",
    createdAt: createdTs,
    updatedAt: createdTs,
  };

  const aliceDoc = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current").set(initialPayload)
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current").get()
  );

  // Non-canonical docId denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("other_doc").set(initialPayload)
  );

  // Owner creates canonical 'current' document
  await assertSucceeds(aliceDoc.set(initialPayload));

  // Owner can read & list own dailyMissions
  await assertSucceeds(aliceDoc.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").get());

  // Cross-user Bob denied read & write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current").update({
      guildCoins: 999,
      updatedAt: nowPast(1000),
    })
  );

  // Valid partial update (claiming a mission, incrementing guildCoins/totalMissionsCompleted & streakDays)
  await assertSucceeds(
    aliceDoc.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 85,
          progress: 1,
          claimed: true,
        },
        initialPayload.missions[1],
        initialPayload.missions[2],
      ],
      guildCoins: 235,
      totalMissionsCompleted: 3,
      streakDays: 2,
      lastCompletedDayKey: "2026-11-29",
      updatedAt: nowPast(1000),
    })
  );

  // Valid streak reset to 0/1 after missing a calendar day
  await assertSucceeds(
    aliceDoc.update({
      dayKey: "2026-12-02",
      streakDays: 1,
      lastCompletedDayKey: "2026-12-02",
      updatedAt: nowPast(700),
    })
  );

  // Reject negative streakDays
  await assertFails(
    aliceDoc.update({
      streakDays: -1,
      updatedAt: nowPast(600),
    })
  );

  // Reject mutating createdAt on update
  await assertFails(
    aliceDoc.update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Reject decreasing guildCoins
  await assertFails(
    aliceDoc.update({
      guildCoins: 100,
      updatedAt: nowPast(500),
    })
  );

  // Reject ghost field & delete
  await assertFails(
    aliceDoc.update({
      adminOverride: true,
      updatedAt: nowPast(500),
    })
  );
  await assertFails(aliceDoc.delete());
});

test("missionRewards: owner logs immutable claims across all_games & chinatown_1965, bounded query, cross-user denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const claimPayload = {
    userId: ALICE_UID,
    dayKey: "2026-11-29",
    rewardType: "MISSION_CLAIM",
    templateId: "gh_play_any_game",
    gameId: "all_games",
    missionTitle: "GuildHall Challenger",
    coinsAwarded: 85,
    createdAt: nowPast(2000),
  };

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_1").set(claimPayload)
  );

  // Owner logs cross-game reward & game-specific reward
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_1").set(claimPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_2").set({
      ...claimPayload,
      rewardType: "DAILY_CHEST",
      templateId: "daily_chest_bonus",
      gameId: "chinatown_1965",
      missionTitle: "Daily Chest Bonus",
      coinsAwarded: 100,
      createdAt: nowPast(1000),
    })
  );

  // Reject unregistered gameId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_bad").set({
      ...claimPayload,
      gameId: "hacked_game",
    })
  );

  // Aligned bounded list query succeeds (matching Kotlin: orderBy createdAt desc limit 20)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("missionRewards")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Unbounded list query fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").get()
  );

  // Immutable: update & delete fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_1").update({
      coinsAwarded: 999,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_1").delete()
  );

  // Cross-user Bob denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("missionRewards").limit(20).get()
  );
});

test("risk_world: rooms, RISK_* actions, 6-player capacity, turn > 6, invites, matchHistory & missionRewards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const riskRoomCode = "RISK42";

  // Host creates risk_world lobby
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(riskRoomCode).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: riskRoomCode,
        phase: "REINFORCE",
      })
    )
  );

  // Guest Bob joins
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(riskRoomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1500),
    })
  );

  // Host starts match on turn 12 in ATTACK phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(riskRoomCode).update({
      status: "IN_PROGRESS",
      year: 12,
      phase: "ATTACK",
      revision: 4,
      boardState: { victoryMode: "SECRET_MISSIONS" },
      updatedAt: nowPast(1200),
    })
  );

  // Bob submits RISK_BLITZ action
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(riskRoomCode)
      .collection("actions")
      .doc("risk_act_1")
      .set({
        roomId: riskRoomCode,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "RISK_BLITZ",
        payload: { fromId: "alaska", toId: "kamchatka", attackDice: 3 },
        processed: false,
        createdAt: nowPast(900),
        updatedAt: nowPast(900),
      })
  );

  // Outsider Carol denied
  await assertFails(carolDb.collection("onlineRooms").doc(riskRoomCode).get());

  // Risk invite & 2-player matchHistory with 42 territories & Risk missionReward succeed
  await assertSucceeds(
    aliceDb.collection("roomInvites").doc("inv_risk").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderAvatarId: 4,
      recipientUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      roomCode: riskRoomCode,
      gameId: "risk_world",
      status: "PENDING",
      createdAt: nowPast(1000),
      updatedAt: nowPast(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("risk_m1").set({
      gameId: "risk_world",
      mode: "ONLINE",
      playerName: "Alice",
      winnerName: "Alice",
      finalCash: 84,
      rank: 1,
      playerCount: 2,
      completedBusinesses: 42,
      createdAt: nowPast(800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc("rew_risk").set({
      userId: ALICE_UID,
      dayKey: "2026-11-29",
      rewardType: "MISSION_CLAIM",
      templateId: "risk_win_1_match",
      gameId: "risk_world",
      missionTitle: "World Conqueror",
      coinsAwarded: 165,
      createdAt: nowPast(700),
    })
  );
});



