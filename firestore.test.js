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

function utcDayKey(offsetDays = 0) {
  const d = new Date(Date.now() + offsetDays * 86400 * 1000);
  const y = d.getUTCFullYear();
  const m = String(d.getUTCMonth() + 1).padStart(2, "0");
  const day = String(d.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function makeRoomPayload(overrides = {}) {
  const ts = nowPast(5000);
  return {
    gameId: "chinatown_1965",
    roomCode: ROOM_CODE,
    hostUid: ALICE_UID,
    memberUids: [ALICE_UID],
    activeMemberUids: [ALICE_UID],
    emptySince: null,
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

function makeInitialMissionsPayload(uid = ALICE_UID, overrides = {}) {
  const ts = nowPast(4000);
  const today = utcDayKey(0);
  return {
    userId: uid,
    dayKey: today,
    rerollCount: 0,
    missions: [
      {
        templateId: "gh_play_any_game",
        gameId: "all_games",
        objectiveType: "PLAY_MATCH",
        target: 1,
        coinReward: 75,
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
    guildCoins: 0,
    totalMissionsCompleted: 0,
    dailyBonusClaimed: false,
    streakDays: 0,
    lastCompletedDayKey: "",
    lastRewardId: "",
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

test("Unauthenticated users cannot read or write onlineRooms, leaderboard, or matchHistory", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload()));
  await assertFails(unauthDb.collection("onlineRooms").doc(ROOM_CODE).get());
  await assertFails(unauthDb.collection("onlineRooms").get());
  await assertFails(unauthDb.collection("leaderboard").limit(10).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyCoinClaims").limit(10).get()
  );
});

test("Host can create lobby room; guest can inspect & join; shadow/ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );

  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("PELL66")
      .set(makeRoomPayload({ roomCode: "PELL66", isAdmin: true }))
  );

  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("BADG68")
      .set(makeRoomPayload({ roomCode: "BADG68", gameId: "unregistered_game" }))
  );

  await assertFails(
    aliceDb
      .collection("onlineRooms")
      .doc("BAYR67")
      .set(makeRoomPayload({ roomCode: "BAYR67", createdAt: new Date(Date.now() + 60000) }))
  );

  await assertSucceeds(bobDb.collection("onlineRooms").doc(ROOM_CODE).get());
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(1000),
    })
  );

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

test("1:30 Empty Online Room Auto-Destruction: rejects premature delete & backdating, allows delete after >= 90s empty", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(2000),
    })
  );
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

  // Cannot delete IN_PROGRESS room while players are active
  await assertFails(aliceDb.collection("onlineRooms").doc(ROOM_CODE).delete());

  // Bob tries to maliciously drop Alice from activeMemberUids while leaving -> REJECTED!
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [],
      emptySince: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Bob leaves temporarily -> removes ONLY self, Alice still active, emptySince stays null
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [ALICE_UID],
      emptySince: null,
      updatedAt: nowPast(1000),
    })
  );

  // Alice tries to backdate emptySince 120s in the past -> REJECTED!
  await assertFails(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [],
      emptySince: nowPast(120_000),
      updatedAt: nowPast(500),
    })
  );

  // Alice leaves cleanly -> activeMemberUids becomes [], emptySince set to current time
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [],
      emptySince: nowPast(1000),
      updatedAt: nowPast(500),
    })
  );

  // Empty for only ~1s (< 90s) -> delete MUST FAIL!
  await assertFails(aliceDb.collection("onlineRooms").doc(ROOM_CODE).delete());
  await assertFails(bobDb.collection("onlineRooms").doc(ROOM_CODE).delete());

  // Bob rejoins before 90s -> activeMemberUids = [BOB_UID], emptySince = null
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [BOB_UID],
      emptySince: null,
      updatedAt: nowPast(200),
    })
  );

  // Simulate room having been empty for 95 seconds (server-side aged timestamp)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(ROOM_CODE).update({
      activeMemberUids: [],
      emptySince: nowPast(95_000),
      updatedAt: nowPast(95_000),
    });
  });

  // Outsider Carol still cannot delete
  await assertFails(carolDb.collection("onlineRooms").doc(ROOM_CODE).delete());

  // Member Bob can now destroy the room because >= 90s passed with 0 active players!
  await assertSucceeds(bobDb.collection("onlineRooms").doc(ROOM_CODE).delete());
});

test("1-Hour Inactive Online Room Auto-Deletion: rejects backdating updatedAt, premature delete & joining expired lobby, allows member delete after >= 1h inactivity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );

  // Host Alice cannot backdate updatedAt by 70 minutes to fake inactivity
  await assertFails(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "DEAL_LOTS",
      revision: 1,
      boardState: { started: true },
      updatedAt: nowPast(70 * 60 * 1000),
    })
  );

  // Start match normally and add Bob so two active members remain
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(2000),
    })
  );

  // Simulate LOBBY inactive for 65 minutes -> outsider Carol cannot join, member Bob can delete
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(ROOM_CODE).update({
      updatedAt: nowPast(65 * 60 * 1000),
    });
  });

  await assertFails(
    carolDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
      ],
      updatedAt: nowPast(500),
    })
  );

  // Move room into IN_PROGRESS while inactive (65m old, even with activeMemberUids non-empty!)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(ROOM_CODE).update({
      status: "IN_PROGRESS",
      year: 2,
      phase: "DEAL_LOTS",
      revision: 3,
      updatedAt: nowPast(65 * 60 * 1000),
    });
  });

  // Outsider Carol still cannot delete the zombie room
  await assertFails(carolDb.collection("onlineRooms").doc(ROOM_CODE).delete());

  // Member Bob can auto-delete the zombie IN_PROGRESS match after >= 1h inactivity even if activeMemberUids wasn't cleared
  await assertSucceeds(bobDb.collection("onlineRooms").doc(ROOM_CODE).delete());
});

test("Online Voice Packets: room members send & list bounded packets, spoofing & outsiders denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1500),
    })
  );

  const pktPayload = {
    roomId: ROOM_CODE,
    senderUid: ALICE_UID,
    packetType: "AUDIO",
    isPrivate: false,
    targetUid: "",
    seq: 1,
    payload: "AQIDBAUGBwg=",
    createdAt: nowPast(500),
  };

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).collection("voicePackets").doc("vp_1").set(pktPayload)
  );

  // Bounded query succeeds for Bob
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("voicePackets")
      .orderBy("createdAt", "desc")
      .limit(40)
      .get()
  );

  // Unbounded query fails
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).collection("voicePackets").get()
  );

  // Spoofing senderUid fails
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).collection("voicePackets").doc("vp_spoof").set(pktPayload)
  );

  // Outsider Carol denied read & write
  await assertFails(
    carolDb.collection("onlineRooms").doc(ROOM_CODE).collection("voicePackets").limit(20).get()
  );
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(ROOM_CODE)
      .collection("voicePackets")
      .doc("vp_carol")
      .set({ ...pktPayload, senderUid: CAROL_UID })
  );
});

test("Global Leaderboard: receipt-verified finished-room increments succeed, unverified farming & double-claim fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const RISK_ROOM = "RISK01";
  const CT_ROOM = "CHIN02";

  // Seed two FINISHED rooms where Alice is a seated member
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("onlineRooms").doc(RISK_ROOM).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: RISK_ROOM,
        memberUids: [ALICE_UID, BOB_UID],
        activeMemberUids: [ALICE_UID],
        roster: [
          { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
          { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
          { uid: "bot_1", name: "Bot 1", colorIndex: 2, isBot: true, ready: true },
          { uid: "bot_2", name: "Bot 2", colorIndex: 3, isBot: true, ready: true },
        ],
        status: "FINISHED",
        phase: "GAME_OVER",
        revision: 12,
        winnerUids: [ALICE_UID],
        finishedPlayerCount: 4,
      })
    );
    await db.collection("onlineRooms").doc(CT_ROOM).set(
      makeRoomPayload({
        gameId: "chinatown_1965",
        roomCode: CT_ROOM,
        memberUids: [ALICE_UID, BOB_UID],
        activeMemberUids: [ALICE_UID],
        roster: [
          { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
          { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
          { uid: "bot_1", name: "Bot 1", colorIndex: 2, isBot: true, ready: true },
        ],
        status: "FINISHED",
        phase: "GAME_OVER",
        revision: 9,
        winnerUids: [ALICE_UID],
        finishedPlayerCount: 3,
      })
    );
  });

  // Zero-stat profile registration succeeds without a match receipt
  const zeroEntry = {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 5,
    totalOnlineWins: 0,
    totalOnlineMatches: 0,
    ratingPoints: 0,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    lastMatchRoomId: "",
    updatedAt: nowPast(2000),
  };
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(zeroEntry));

  // Unverified stat inflation without a finished room receipt REJECTED!
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalOnlineWins: 1,
      totalOnlineMatches: 1,
      ratingPoints: 100,
      riskWins: 1,
      riskMatches: 1,
      riskPoints: 100,
      lastMatchRoomId: RISK_ROOM,
      updatedAt: nowPast(1500),
    })
  );

  // Valid atomic Risk match receipt + leaderboard increment SUCCEEDS
  const riskBatch = aliceDb.batch();
  riskBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(RISK_ROOM),
    {
      userId: ALICE_UID,
      roomId: RISK_ROOM,
      gameId: "risk_world",
      won: true,
      pointsAwarded: 100,
      createdAt: nowPast(1200),
    }
  );
  riskBatch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 100,
    riskWins: 1,
    riskMatches: 1,
    riskPoints: 100,
    lastMatchRoomId: RISK_ROOM,
    updatedAt: nowPast(1200),
  });
  await assertSucceeds(riskBatch.commit());

  // Replaying the same RISK_ROOM receipt REJECTED!
  const replayBatch = aliceDb.batch();
  replayBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(RISK_ROOM),
    {
      userId: ALICE_UID,
      roomId: RISK_ROOM,
      gameId: "risk_world",
      won: true,
      pointsAwarded: 100,
      createdAt: nowPast(900),
    }
  );
  replayBatch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    totalOnlineWins: 2,
    totalOnlineMatches: 2,
    ratingPoints: 200,
    riskWins: 2,
    riskMatches: 2,
    riskPoints: 200,
    lastMatchRoomId: RISK_ROOM,
    updatedAt: nowPast(900),
  });
  await assertFails(replayBatch.commit());

  // Valid atomic Chinatown match receipt + leaderboard increment SUCCEEDS
  const ctBatch = aliceDb.batch();
  ctBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(CT_ROOM),
    {
      userId: ALICE_UID,
      roomId: CT_ROOM,
      gameId: "chinatown_1965",
      won: true,
      pointsAwarded: 90,
      createdAt: nowPast(800),
    }
  );
  ctBatch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    totalOnlineWins: 2,
    totalOnlineMatches: 2,
    ratingPoints: 190,
    chinatownWins: 1,
    chinatownMatches: 1,
    chinatownPoints: 90,
    lastMatchRoomId: CT_ROOM,
    updatedAt: nowPast(800),
  });
  await assertSucceeds(ctBatch.commit());

  // Identity-only display name & avatar update without changing stats SUCCEEDS
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Commander Alice",
      avatarId: 12,
      updatedAt: nowPast(500),
    })
  );

  // Bob can query top 50, cannot query unbounded, cannot overwrite Alice
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("ratingPoints", "desc").limit(50).get()
  );
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: nowPast(300) })
  );
});

test("Blocked Users: owner blocks user, server rejects friend requests & room invites from blocked pair", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Cannot block self
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(ALICE_UID).set({
      blockedUid: ALICE_UID,
      blockedName: "Alice",
      blockedAvatarId: 1,
      createdAt: nowPast(1000),
    })
  );

  // Alice blocks Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).set({
      blockedUid: BOB_UID,
      blockedName: "Bob",
      blockedAvatarId: 9,
      createdAt: nowPast(1000),
    })
  );

  // Bob cannot read Alice's blocklist
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blockedUsers").get()
  );

  // Bob tries to send a friend request to Alice -> SERVER REJECTED!
  await assertFails(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: BOB_UID,
      recipientUid: ALICE_UID,
      requesterName: "Bob",
      requesterAvatarId: 9,
      recipientName: "Alice",
      recipientAvatarId: 4,
      status: "PENDING",
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Bob tries to send a room invite to Alice -> SERVER REJECTED!
  await assertFails(
    bobDb.collection("roomInvites").doc("inv_blocked").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      senderAvatarId: 9,
      recipientUid: ALICE_UID,
      participantUids: [BOB_UID, ALICE_UID],
      roomCode: ROOM_CODE,
      gameId: "risk_world",
      status: "PENDING",
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // Alice hosts an open lobby -> blocked Bob CANNOT join Alice's lobby!
  await assertSucceeds(aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload()));
  await assertFails(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(400),
    })
  );

  // Alice unblocks Bob -> friend request now succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blockedUsers").doc(BOB_UID).delete()
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(`${ALICE_UID}_${BOB_UID}`).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: BOB_UID,
      recipientUid: ALICE_UID,
      requesterName: "Bob",
      requesterAvatarId: 9,
      recipientName: "Alice",
      recipientAvatarId: 4,
      status: "PENDING",
      createdAt: nowPast(300),
      updatedAt: nowPast(300),
    })
  );
});

test("Daily Free Coins (7-day UTC streak) & Server-Safe Coin Wallet Anti-Cheat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const today = utcDayKey(0);
  const yesterday = utcDayKey(-1);
  const tomorrow = utcDayKey(1);

  const walletRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");
  const todayClaimRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyCoinClaims").doc(today);

  // Cannot create wallet with free 500 coins
  await assertFails(walletRef.set(makeInitialMissionsPayload(ALICE_UID, { guildCoins: 500 })));

  // Valid initial wallet creation with 0 coins
  await assertSucceeds(walletRef.set(makeInitialMissionsPayload(ALICE_UID)));

  // Direct coin inflation without atomic receipt REJECTED!
  await assertFails(
    walletRef.update({
      guildCoins: 100,
      updatedAt: nowPast(500),
    })
  );

  // Forging tomorrow's UTC date or skipping to Day 7 (150 coins) REJECTED!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyCoinClaims").doc(tomorrow).set({
      userId: ALICE_UID,
      utcDayKey: tomorrow,
      streakDay: 1,
      coinsAwarded: 25,
      createdAt: nowPast(500),
    })
  );
  await assertFails(
    todayClaimRef.set({
      userId: ALICE_UID,
      utcDayKey: today,
      streakDay: 7,
      coinsAwarded: 150,
      createdAt: nowPast(500),
    })
  );

  // Valid atomic Day 1 claim (25 coins) via batch write
  const batch1 = aliceDb.batch();
  batch1.set(todayClaimRef, {
    userId: ALICE_UID,
    utcDayKey: today,
    streakDay: 1,
    coinsAwarded: 25,
    createdAt: nowPast(500),
  });
  batch1.update(walletRef, {
    guildCoins: 25,
    lastRewardId: today,
    updatedAt: nowPast(500),
  });
  await assertSucceeds(batch1.commit());

  // Attempting to double-claim today's daily free coin REJECTED!
  await assertFails(
    todayClaimRef.set({
      userId: ALICE_UID,
      utcDayKey: today,
      streakDay: 1,
      coinsAwarded: 25,
      createdAt: nowPast(300),
    })
  );

  // Complete all 3 mission slots before claiming rewards (SEC-02 enforces progress >= target!)
  await assertSucceeds(
    walletRef.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 75,
          progress: 1,
          claimed: false,
        },
        {
          templateId: "ct_build_4_shops",
          gameId: "chinatown_1965",
          objectiveType: "BUILD_SHOPS",
          target: 4,
          coinReward: 70,
          progress: 4,
          claimed: false,
        },
        {
          templateId: "ct_win_1_match",
          gameId: "chinatown_1965",
          objectiveType: "WIN_MATCH",
          target: 1,
          coinReward: 160,
          progress: 1,
          claimed: false,
        },
      ],
      updatedAt: nowPast(450),
    })
  );

  // Valid atomic mission claim for slot 0 (gh_play_any_game = 75 coins)
  const slot0Id = `${today}_slot0`;
  const slot0Ref = aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(slot0Id);
  const batchSlot0 = aliceDb.batch();
  batchSlot0.set(slot0Ref, {
    userId: ALICE_UID,
    dayKey: today,
    rewardType: "MISSION_CLAIM",
    slotIndex: 0,
    templateId: "gh_play_any_game",
    gameId: "all_games",
    missionTitle: "GuildHall Warm-Up",
    coinsAwarded: 75,
    createdAt: nowPast(400),
  });
  batchSlot0.update(walletRef, {
    guildCoins: 100, // 25 + 75
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: slot0Id,
    updatedAt: nowPast(400),
  });
  await assertSucceeds(batchSlot0.commit());

  // Claiming Daily Chest BEFORE all 3 slots (slot0..2) are claimed REJECTED!
  const chestId = `${today}_daily_chest_bonus`;
  const chestRef = aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(chestId);
  await assertFails(
    chestRef.set({
      userId: ALICE_UID,
      dayKey: today,
      rewardType: "DAILY_CHEST",
      slotIndex: -1,
      templateId: "daily_chest_bonus",
      gameId: "all_games",
      missionTitle: "Daily Chest Bonus",
      coinsAwarded: 100,
      createdAt: nowPast(350),
    })
  );

  // Attempting a 4th mission slot (slot3) or inflating reward REJECTED!
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("missionRewards")
      .doc(`${today}_slot3`)
      .set({
        userId: ALICE_UID,
        dayKey: today,
        rewardType: "MISSION_CLAIM",
        slotIndex: 3,
        templateId: "ct_build_4_shops",
        gameId: "chinatown_1965",
        missionTitle: "Overflow Slot",
        coinsAwarded: 70,
        createdAt: nowPast(340),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("missionRewards")
      .doc(`${today}_slot1`)
      .set({
        userId: ALICE_UID,
        dayKey: today,
        rewardType: "MISSION_CLAIM",
        slotIndex: 1,
        templateId: "ct_build_4_shops",
        gameId: "chinatown_1965",
        missionTitle: "Hacked Reward",
        coinsAwarded: 500, // actual is 70!
        createdAt: nowPast(330),
      })
  );

  // Claim slots 1 & 2, then Daily Chest SUCCEEDS!
  const slot1Id = `${today}_slot1`;
  const batchSlot1 = aliceDb.batch();
  batchSlot1.set(aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(slot1Id), {
    userId: ALICE_UID,
    dayKey: today,
    rewardType: "MISSION_CLAIM",
    slotIndex: 1,
    templateId: "ct_build_4_shops",
    gameId: "chinatown_1965",
    missionTitle: "Shop Builder",
    coinsAwarded: 70,
    createdAt: nowPast(310),
  });
  batchSlot1.update(walletRef, {
    guildCoins: 170,
    totalMissionsCompleted: 2,
    lastRewardId: slot1Id,
    updatedAt: nowPast(310),
  });
  await assertSucceeds(batchSlot1.commit());

  const slot2Id = `${today}_slot2`;
  const batchSlot2 = aliceDb.batch();
  batchSlot2.set(aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(slot2Id), {
    userId: ALICE_UID,
    dayKey: today,
    rewardType: "MISSION_CLAIM",
    slotIndex: 2,
    templateId: "ct_win_1_match",
    gameId: "chinatown_1965",
    missionTitle: "Chinatown Tycoon",
    coinsAwarded: 160,
    createdAt: nowPast(290),
  });
  batchSlot2.update(walletRef, {
    guildCoins: 330,
    totalMissionsCompleted: 3,
    lastRewardId: slot2Id,
    updatedAt: nowPast(290),
  });
  await assertSucceeds(batchSlot2.commit());

  const batchChest = aliceDb.batch();
  batchChest.set(chestRef, {
    userId: ALICE_UID,
    dayKey: today,
    rewardType: "DAILY_CHEST",
    slotIndex: -1,
    templateId: "daily_chest_bonus",
    gameId: "all_games",
    missionTitle: "Daily Chest Bonus",
    coinsAwarded: 100,
    createdAt: nowPast(250),
  });
  batchChest.update(walletRef, {
    guildCoins: 430,
    dailyBonusClaimed: true,
    lastRewardId: chestId,
    updatedAt: nowPast(250),
  });
  await assertSucceeds(batchChest.commit());

  // Valid atomic coin spend (-30 coins) via coinTransactions
  const spendTxId = "tx_avatar_frame_1";
  const spendTxRef = aliceDb.collection("users").doc(ALICE_UID).collection("coinTransactions").doc(spendTxId);
  const spendBatch = aliceDb.batch();
  spendBatch.set(spendTxRef, {
    userId: ALICE_UID,
    itemId: "gold_frame",
    delta: -30,
    createdAt: nowPast(200),
  });
  spendBatch.update(walletRef, {
    guildCoins: 400, // 430 - 30
    lastRewardId: spendTxId,
    updatedAt: nowPast(200),
  });
  await assertSucceeds(spendBatch.commit());

  // Verify Day 2 escalating streak (40 coins) works when yesterday's Day 1 claim exists for Bob
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("dailyCoinClaims")
      .doc(yesterday)
      .set({
        userId: BOB_UID,
        utcDayKey: yesterday,
        streakDay: 1,
        coinsAwarded: 25,
        createdAt: nowPast(86400 * 1000),
      });
  });
  const bobWallet = bobDb.collection("users").doc(BOB_UID).collection("dailyMissions").doc("current");
  await assertSucceeds(bobWallet.set(makeInitialMissionsPayload(BOB_UID)));
  const bobDay2Batch = bobDb.batch();
  bobDay2Batch.set(
    bobDb.collection("users").doc(BOB_UID).collection("dailyCoinClaims").doc(today),
    {
      userId: BOB_UID,
      utcDayKey: today,
      streakDay: 2,
      coinsAwarded: 40,
      createdAt: nowPast(300),
    }
  );
  bobDay2Batch.update(bobWallet, {
    guildCoins: 40,
    lastRewardId: today,
    updatedAt: nowPast(300),
  });
  await assertSucceeds(bobDay2Batch.commit());
});

test("Filtered onlineRooms query succeeds for member; unfiltered query fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("onlineRooms").get());
});

test("In-progress room actions & finished lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ROOM_CODE).set(makeRoomPayload())
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(2000),
    })
  );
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
  await assertFails(carolDb.collection("onlineRooms").doc(ROOM_CODE).get());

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
      gameId: "risk_world",
      mode: "ONLINE",
      playerName: "Alice",
      winnerName: "Alice",
      finalCash: 84,
      rank: 1,
      playerCount: 4,
      completedBusinesses: 42,
      createdAt: nowPast(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );
});

function pairId(uidA, uidB) {
  return uidA < uidB ? `${uidA}_${uidB}` : `${uidB}_${uidA}`;
}

async function seedAcceptedFriendship(uidA, uidB) {
  const ts = nowPast(4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("friendships")
      .doc(pairId(uidA, uidB))
      .set({
        memberUids: [uidA, uidB].sort(),
        requesterUid: uidA,
        recipientUid: uidB,
        requesterName: "Alice",
        requesterAvatarId: 0,
        recipientName: "Bob",
        recipientAvatarId: 1,
        status: "ACCEPTED",
        createdAt: ts,
        updatedAt: ts,
      });
  });
}

function makeDirectCallPayload(callId, callerUid, calleeUid, overrides = {}) {
  const ts = nowPast(1500);
  return {
    callId,
    callerUid,
    callerName: "Alice",
    callerAvatarId: 0,
    calleeUid,
    calleeName: "Bob",
    calleeAvatarId: 1,
    participantUids: [callerUid, calleeUid],
    status: "RINGING",
    endedByUid: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("CallPrivacy settings and callExceptions enforce strict owner-only isolation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(1500);

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("callPrivacy").doc("settings").get()
  );

  // Alice writes her own call privacy settings & call-ban exception
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("callPrivacy")
      .doc("settings")
      .set({
        userId: ALICE_UID,
        whoCanCall: "NOBODY",
        inMatchDnd: true,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("callExceptions")
      .doc(BOB_UID)
      .set({
        targetUid: BOB_UID,
        targetName: "Bob",
        targetAvatarId: 1,
        rule: "NEVER_ALLOW",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Bob CANNOT inspect Alice's privacy tier or call-ban list (zero leakage)
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("callPrivacy").doc("settings").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("callExceptions").doc(BOB_UID).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("callExceptions").get()
  );

  // Alice cannot add herself to her own exception list or write an invalid rule
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("callExceptions")
      .doc(ALICE_UID)
      .set({
        targetUid: ALICE_UID,
        targetName: "Alice",
        targetAvatarId: 0,
        rule: "ALWAYS_ALLOW",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("callPrivacy")
      .doc("settings")
      .update({ whoCanCall: "EVERYONE", updatedAt: nowPast(500) })
  );
});

test("DirectCall server-side privacy gate enforces Friendship, Nobody, AlwaysAllow, Call-Ban, Block, and In-Match DND", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = nowPast(2000);

  // 1. Non-friends cannot call each other
  await assertFails(
    aliceDb.collection("directCalls").doc("dc_not_friend").set(
      makeDirectCallPayload("dc_not_friend", ALICE_UID, BOB_UID)
    )
  );

  // 2. Once accepted friends, default privacy (no settings doc yet) allows calling
  await seedAcceptedFriendship(ALICE_UID, BOB_UID);
  await assertSucceeds(
    aliceDb.collection("directCalls").doc("dc_default_ok").set(
      makeDirectCallPayload("dc_default_ok", ALICE_UID, BOB_UID)
    )
  );

  // 3. Call-Ban (NEVER_ALLOW) blocks Alice from calling Bob WITHOUT blocking or unfriending
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("callExceptions")
      .doc(ALICE_UID)
      .set({
        targetUid: ALICE_UID,
        targetName: "Alice",
        targetAvatarId: 0,
        rule: "NEVER_ALLOW",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertFails(
    aliceDb.collection("directCalls").doc("dc_callbanned").set(
      makeDirectCallPayload("dc_callbanned", ALICE_UID, BOB_UID)
    )
  );
  // Friendship still exists and Alice can still send a room invite while call-banned
  await assertSucceeds(
    aliceDb.collection("roomInvites").doc("inv_still_friends").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderAvatarId: 0,
      recipientUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      roomCode: ROOM_CODE,
      gameId: "chinatown_1965",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 4. Bob sets whoCanCall = NOBODY -> blocks Carol (even as friend), allows Alice ONLY with ALWAYS_ALLOW
  await seedAcceptedFriendship(CAROL_UID, BOB_UID);
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("callPrivacy")
      .doc("settings")
      .set({
        userId: BOB_UID,
        whoCanCall: "NOBODY",
        inMatchDnd: false,
        updatedAt: ts,
      })
  );
  await assertFails(
    carolDb.collection("directCalls").doc("dc_nobody_carol").set(
      makeDirectCallPayload("dc_nobody_carol", CAROL_UID, BOB_UID)
    )
  );
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("callExceptions")
      .doc(ALICE_UID)
      .update({
        rule: "ALWAYS_ALLOW",
        updatedAt: nowPast(1000),
      })
  );
  await assertSucceeds(
    aliceDb.collection("directCalls").doc("dc_always_allow").set(
      makeDirectCallPayload("dc_always_allow", ALICE_UID, BOB_UID)
    )
  );

  // 5. In-Match DND blocks even ALWAYS_ALLOW callers while callee has an active game
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("callPrivacy")
      .doc("settings")
      .update({
        inMatchDnd: true,
        updatedAt: nowPast(800),
      })
  );
  await assertSucceeds(
    bobDb.collection("playerProfiles").doc(BOB_UID).set({
      uid: BOB_UID,
      friendCode: "BOB123",
      displayName: "Bob",
      avatarId: 1,
      online: true,
      statusText: "Playing Chinatown",
      activeGameId: "chinatown_1965",
      lastSeenAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("directCalls").doc("dc_dnd_match").set(
      makeDirectCallPayload("dc_dnd_match", ALICE_UID, BOB_UID)
    )
  );
  // Once Bob leaves the match (activeGameId == ''), Alice can call again
  await assertSucceeds(
    bobDb.collection("playerProfiles").doc(BOB_UID).update({
      activeGameId: "",
      statusText: "In GuildHall",
      updatedAt: nowPast(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("directCalls").doc("dc_after_match").set(
      makeDirectCallPayload("dc_after_match", ALICE_UID, BOB_UID)
    )
  );

  // 6. Blocking ALWAYS overrides ALWAYS_ALLOW in both directions
  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("blockedUsers")
      .doc(ALICE_UID)
      .set({
        blockedUid: ALICE_UID,
        blockedName: "Alice",
        blockedAvatarId: 0,
        createdAt: nowPast(400),
      })
  );
  await assertFails(
    aliceDb.collection("directCalls").doc("dc_blocked_overrides").set(
      makeDirectCallPayload("dc_blocked_overrides", ALICE_UID, BOB_UID)
    )
  );
});

test("DirectCall lifecycle, scoped list query, and synchronous voicePackets revocation work", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  await seedAcceptedFriendship(ALICE_UID, BOB_UID);

  const callId = "dc_live_101";
  const callRefAlice = aliceDb.collection("directCalls").doc(callId);
  const callRefBob = bobDb.collection("directCalls").doc(callId);

  await assertSucceeds(callRefAlice.set(makeDirectCallPayload(callId, ALICE_UID, BOB_UID)));

  // Scoped list query succeeds for participants; unfiltered fails; outsider denied
  await assertSucceeds(
    bobDb.collection("directCalls").where("participantUids", "array-contains", BOB_UID).limit(20).get()
  );
  await assertFails(bobDb.collection("directCalls").limit(20).get());
  await assertFails(carolDb.collection("directCalls").doc(callId).get());

  // Voice packets rejected while still RINGING
  await assertFails(
    callRefAlice.collection("voicePackets").doc("va_early").set({
      callId,
      senderUid: ALICE_UID,
      packetType: "AUDIO",
      isPrivate: true,
      targetUid: BOB_UID,
      seq: 1,
      payload: "AQIDBA==",
      createdAt: nowPast(800),
    })
  );

  // Caller cannot self-answer; Callee answers -> ACTIVE
  await assertFails(
    callRefAlice.update({ status: "ACTIVE", endedByUid: "", updatedAt: nowPast(700) })
  );
  await assertSucceeds(
    callRefBob.update({ status: "ACTIVE", endedByUid: "", updatedAt: nowPast(600) })
  );

  // While ACTIVE, both Alice and Bob can send/read/prune voicePackets; Carol cannot
  await assertSucceeds(
    callRefAlice.collection("voicePackets").doc("va_1").set({
      callId,
      senderUid: ALICE_UID,
      packetType: "AUDIO",
      isPrivate: true,
      targetUid: BOB_UID,
      seq: 1,
      payload: "AQIDBA==",
      createdAt: nowPast(500),
    })
  );
  await assertSucceeds(
    callRefBob.collection("voicePackets").orderBy("createdAt", "desc").limit(40).get()
  );
  await assertFails(
    carolDb.collection("directCalls").doc(callId).collection("voicePackets").limit(10).get()
  );
  await assertSucceeds(callRefAlice.collection("voicePackets").doc("va_1").delete());

  // Either participant ends call -> terminal lock + synchronous voicePackets denial
  await assertSucceeds(
    callRefAlice.update({ status: "ENDED", endedByUid: ALICE_UID, updatedAt: nowPast(300) })
  );
  await assertFails(
    callRefBob.update({ status: "ACTIVE", endedByUid: "", updatedAt: nowPast(200) })
  );
  await assertFails(
    callRefBob.collection("voicePackets").doc("va_after_end").set({
      callId,
      senderUid: BOB_UID,
      packetType: "AUDIO",
      isPrivate: true,
      targetUid: ALICE_UID,
      seq: 2,
      payload: "AQIDBA==",
      createdAt: nowPast(100),
    })
  );
});

test("Terraforming Mars online room, actions, solo matchHistory, mission rewards, and leaderboard receipts succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const marsRoom = "MARS99";
  const ts = nowPast(2000);
  const today = utcDayKey(0);

  // 1. Create Terraforming Mars online room in MARS_CORP_SELECT
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(marsRoom).set(
      makeRoomPayload({
        gameId: "terraforming_mars",
        roomCode: marsRoom,
        phase: "MARS_CORP_SELECT",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts match -> MARS_PRELUDE (Prelude Expansion)
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(marsRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(marsRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "MARS_PRELUDE",
      revision: 1,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: "bot_mars_1", name: "Bot 1", colorIndex: 2, ready: true, isBot: true },
        { uid: "bot_mars_2", name: "Bot 2", colorIndex: 3, ready: true, isBot: true },
        { uid: "bot_mars_3", name: "Bot 3", colorIndex: 4, ready: true, isBot: true },
      ],
      boardState: { marsStateJson: "{\"generation\":1,\"phase\":\"MARS_PRELUDE\"}" },
      updatedAt: nowPast(1700),
    })
  );

  // 3. Bob submits MARS_PLAY_PRELUDE_CARD, expansion prompt actions, Undo, and lifecycle actions
  const marsValidActions = [
    "MARS_PLAY_PRELUDE_CARD",
    "MARS_PLAY_PROJECT_CARD",
    "MARS_UNDO_MILESTONE_OR_AWARD",
    "MARS_RESOLVE_AWARD_PROMPT",
    "MARS_RESOLVE_PRODUCTION_PROMPT",
    "MARS_RESOLVE_OPTION_PROMPT",
    "MARS_RESOLVE_KEEP_CARDS_PROMPT",
    "MARS_RESOLVE_REFRESH_ACTION_PROMPT",
    "MARS_HEARTBEAT",
    "MARS_DISCONNECT",
    "MARS_RECLAIM_SEAT",
  ];
  for (let i = 0; i < marsValidActions.length; i++) {
    const actionType = marsValidActions[i];
    await assertSucceeds(
      bobDb
        .collection("onlineRooms")
        .doc(marsRoom)
        .collection("actions")
        .doc(`mars_act_${i + 1}`)
        .set({
          roomId: marsRoom,
          senderUid: BOB_UID,
          hostUid: ALICE_UID,
          memberUids: [ALICE_UID, BOB_UID],
          actionType,
          payload: { marsActionJson: JSON.stringify({ kind: actionType }) },
          processed: false,
          createdAt: nowPast(1500 - i * 10),
          updatedAt: nowPast(1500 - i * 10),
        })
    );
  }

  // Host transitions to MARS_ACTION and then MARS_GAME_OVER + FINISHED
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(marsRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "MARS_ACTION",
      revision: 2,
      boardState: { marsStateJson: "{\"generation\":1,\"phase\":\"MARS_ACTION\"}" },
      updatedAt: nowPast(1350),
    })
  );

  // Negative check: unregistered phase & invalid actionType & outsider write REJECTED!
  await assertFails(
    aliceDb.collection("onlineRooms").doc(marsRoom).update({
      phase: "MARS_UNKNOWN_PHASE",
      revision: 3,
      updatedAt: nowPast(1300),
    })
  );
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(marsRoom)
      .collection("actions")
      .doc("mars_bad_act")
      .set({
        roomId: marsRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "MARS_HACK_TR",
        payload: { marsActionJson: "{}" },
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(marsRoom)
      .collection("actions")
      .doc("mars_outsider_act")
      .set({
        roomId: marsRoom,
        senderUid: CAROL_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "MARS_PLAY_PROJECT_CARD",
        payload: { marsActionJson: "{}" },
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );

  // 4. Host finishes Mars match -> MARS_GAME_OVER + FINISHED with authoritative winnerUids
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(marsRoom).update({
      status: "FINISHED",
      year: 11,
      phase: "MARS_GAME_OVER",
      revision: 3,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 5,
      boardState: { marsStateJson: "{\"generation\":11,\"phase\":\"MARS_GAME_OVER\"}" },
      updatedAt: nowPast(1200),
    })
  );

  // Negative check: unverified Mars leaderboard increment without receipt REJECTED!
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      avatarId: 0,
      totalOnlineWins: 1,
      totalOnlineMatches: 1,
      ratingPoints: 120,
      riskWins: 0,
      riskMatches: 0,
      riskPoints: 0,
      chinatownWins: 0,
      chinatownMatches: 0,
      chinatownPoints: 0,
      marsWins: 1,
      marsMatches: 1,
      marsPoints: 120,
      lastMatchRoomId: marsRoom,
      updatedAt: nowPast(1100),
    })
  );

  // 5. Alice records Mars online leaderboard receipt + stats atomically
  const receiptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("onlineMatchReceipts")
    .doc(marsRoom);
  const lbRef = aliceDb.collection("leaderboard").doc(ALICE_UID);
  const lbBatch = aliceDb.batch();
  lbBatch.set(receiptRef, {
    userId: ALICE_UID,
    roomId: marsRoom,
    gameId: "terraforming_mars",
    won: true,
    pointsAwarded: 120,
    createdAt: nowPast(1000),
  });
  lbBatch.set(lbRef, {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 0,
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 120,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    marsWins: 1,
    marsMatches: 1,
    marsPoints: 120,
    lastMatchRoomId: marsRoom,
    updatedAt: nowPast(1000),
  });
  await assertSucceeds(lbBatch.commit());

  // 6. Alice saves a 1-player 14-Generation Solo Mars matchHistory record
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("mars_solo_1")
      .set({
        gameId: "terraforming_mars",
        mode: "PASS_AND_PLAY",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 84,
        rank: 1,
        playerCount: 1,
        completedBusinesses: 14,
        createdAt: ts,
      })
  );

  // 7. Alice claims a Mars daily mission reward (mars_play_5_projects = 65 coins)
  const walletRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");
  await assertSucceeds(
    walletRef.set(
      makeInitialMissionsPayload(ALICE_UID, {
        missions: [
          {
            templateId: "mars_play_5_projects",
            gameId: "terraforming_mars",
            objectiveType: "MARS_PLAY_PROJECTS",
            target: 5,
            coinReward: 65,
            progress: 5,
            claimed: false,
          },
          {
            templateId: "ct_build_4_shops",
            gameId: "chinatown_1965",
            objectiveType: "BUILD_SHOPS",
            target: 4,
            coinReward: 70,
            progress: 0,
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
      })
    )
  );
  const marsSlotId = `${today}_slot0`;
  const missionBatch = aliceDb.batch();
  missionBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(marsSlotId),
    {
      userId: ALICE_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "mars_play_5_projects",
      gameId: "terraforming_mars",
      missionTitle: "Project Pipeline",
      coinsAwarded: 65,
      createdAt: nowPast(600),
    }
  );
  missionBatch.update(walletRef, {
    guildCoins: 65,
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: marsSlotId,
    updatedAt: nowPast(600),
  });
  await assertSucceeds(missionBatch.commit());
});

test("Risk online room lifecycle, SETUP_CAPITALS / PLACE_AIRFIELD phases, RISK_SELECT_ATTACK_FOCUS, lifecycle actions, missions, and negative guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const riskRoom = "RISK88";
  const today = utcDayKey(0);

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(riskRoom).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: riskRoom,
        phase: "REINFORCE",
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(riskRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1800),
    })
  );

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(riskRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "SETUP_CAPITALS",
      revision: 1,
      boardState: { riskStateJson: "{\"phase\":\"SETUP_CAPITALS\"}" },
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(riskRoom).update({
      phase: "ATTACK",
      revision: 2,
      boardState: { riskStateJson: "{\"phase\":\"ATTACK\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // Guest submits RISK_SELECT_ATTACK_FOCUS, PLACE_AIRFIELD, and lifecycle actions
  const riskValidActions = [
    "RISK_SELECT_ATTACK_FOCUS",
    "RISK_ATTACK",
    "RISK_PLACE_AIRFIELD",
    "RISK_FORTIFY",
    "RISK_HEARTBEAT",
    "RISK_DISCONNECT",
    "RISK_RECLAIM_SEAT",
  ];
  for (let i = 0; i < riskValidActions.length; i++) {
    await assertSucceeds(
      bobDb
        .collection("onlineRooms")
        .doc(riskRoom)
        .collection("actions")
        .doc(`risk_act_${i + 1}`)
        .set({
          roomId: riskRoom,
          senderUid: BOB_UID,
          hostUid: ALICE_UID,
          memberUids: [ALICE_UID, BOB_UID],
          actionType: riskValidActions[i],
          payload: { territoryId: "alaska" },
          processed: false,
          createdAt: nowPast(1500 - i * 10),
          updatedAt: nowPast(1500 - i * 10),
        })
    );
  }

  // Negative checks: unknown Risk action, bad phase, outsider write REJECTED!
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(riskRoom)
      .collection("actions")
      .doc("risk_bad_action")
      .set({
        roomId: riskRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "RISK_NUKE_MAP",
        payload: {},
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(riskRoom).update({
      phase: "RISK_UNKNOWN_PHASE",
      revision: 3,
      updatedAt: nowPast(1250),
    })
  );
  await assertFails(
    carolDb.collection("onlineRooms").doc(riskRoom).get()
  );

  // Risk daily mission claim (risk_win_1_match = 170 coins) — assigned & completed in slot 0
  const walletRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");
  await assertSucceeds(
    walletRef.set(
      makeInitialMissionsPayload(ALICE_UID, {
        missions: [
          {
            templateId: "risk_win_1_match",
            gameId: "risk_world",
            objectiveType: "WIN_MATCH",
            target: 1,
            coinReward: 170,
            progress: 1,
            claimed: false,
          },
          {
            templateId: "ct_build_4_shops",
            gameId: "chinatown_1965",
            objectiveType: "BUILD_SHOPS",
            target: 4,
            coinReward: 70,
            progress: 0,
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
      })
    )
  );
  const riskSlotId = `${today}_slot0`;
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(riskSlotId),
    {
      userId: ALICE_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "risk_win_1_match",
      gameId: "risk_world",
      missionTitle: "Global Domination",
      coinsAwarded: 170,
      createdAt: nowPast(500),
    }
  );
  batch.update(walletRef, {
    guildCoins: 170,
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: riskSlotId,
    updatedAt: nowPast(500),
  });
  await assertSucceeds(batch.commit());
});

test("Chinatown extended actions (UNDO_BUILD, CHINATOWN_HEARTBEAT/DISCONNECT/RECLAIM_SEAT), matchHistory, and invalid action guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ctRoom = "CHIN99";

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ctRoom).set(makeRoomPayload({ roomCode: ctRoom }))
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(ctRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(ctRoom).update({
      status: "IN_PROGRESS",
      year: 2,
      phase: "BUILD",
      revision: 1,
      boardState: { phase: "BUILD" },
      updatedAt: nowPast(1600),
    })
  );

  for (const act of ["UNDO_BUILD", "CHINATOWN_HEARTBEAT", "CHINATOWN_DISCONNECT", "CHINATOWN_RECLAIM_SEAT"]) {
    await assertSucceeds(
      bobDb
        .collection("onlineRooms")
        .doc(ctRoom)
        .collection("actions")
        .doc(`ct_${act}`)
        .set({
          roomId: ctRoom,
          senderUid: BOB_UID,
          hostUid: ALICE_UID,
          memberUids: [ALICE_UID, BOB_UID],
          actionType: act,
          payload: {},
          processed: false,
          createdAt: nowPast(1400),
          updatedAt: nowPast(1400),
        })
    );
  }

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(ctRoom)
      .collection("actions")
      .doc("ct_invalid")
      .set({
        roomId: ctRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "CHINATOWN_PRINT_MONEY",
        payload: {},
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("ct_match_1")
      .set({
        gameId: "chinatown_1965",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 920000,
        rank: 1,
        playerCount: 4,
        completedBusinesses: 5,
        createdAt: nowPast(500),
      })
  );
});

test("Dead of Winter online room lifecycle, PLAYER_TURNS/COLONY_PHASE, DOW_* actions, matchHistory, and invalid action guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const dowRoom = "DOWW77";

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).set(
      makeRoomPayload({
        gameId: "dead_of_winter",
        roomCode: dowRoom,
        phase: "PLAYER_TURNS",
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(dowRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PLAYER_TURNS",
      revision: 1,
      boardState: { json: "{\"round\":1,\"phase\":\"PLAYER_TURNS\"}" },
      updatedAt: nowPast(1600),
    })
  );

  const dowValidActions = [
    "DOW_MOVE",
    "DOW_SEARCH",
    "DOW_RESOLVE_SEARCH",
    "DOW_ATTACK_ZOMBIE",
    "DOW_BARRICADE",
    "DOW_ADD_TO_CRISIS",
    "DOW_RESOLVE_CROSSROADS",
    "DOW_CHOOSE_BITE_SPREAD",
    "DOW_END_TURN",
    "DOW_RESOLVE_COLONY_PHASE",
    "DOW_HEARTBEAT",
    "DOW_DISCONNECT",
    "DOW_RECLAIM_SEAT",
  ];
  for (let i = 0; i < dowValidActions.length; i++) {
    await assertSucceeds(
      bobDb
        .collection("onlineRooms")
        .doc(dowRoom)
        .collection("actions")
        .doc(`dow_act_${i + 1}`)
        .set({
          roomId: dowRoom,
          senderUid: BOB_UID,
          hostUid: ALICE_UID,
          memberUids: [ALICE_UID, BOB_UID],
          actionType: dowValidActions[i],
          payload: { actionJson: JSON.stringify({ actionType: dowValidActions[i] }) },
          processed: false,
          createdAt: nowPast(1500 - i * 10),
          updatedAt: nowPast(1500 - i * 10),
        })
    );
  }

  // Negative checks: unregistered DOW action, invalid phase, outsider read/write REJECTED
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(dowRoom)
      .collection("actions")
      .doc("dow_bad_action")
      .set({
        roomId: dowRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "DOW_UNREGISTERED_ACTION",
        payload: {},
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(dowRoom).update({
      phase: "DOW_UNKNOWN_PHASE",
      revision: 2,
      updatedAt: nowPast(1250),
    })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(dowRoom).get());

  // Advance through COLONY_PHASE -> FINISHED / GAME_OVER
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).update({
      phase: "COLONY_PHASE",
      revision: 2,
      boardState: { json: "{\"round\":1,\"phase\":\"COLONY_PHASE\"}" },
      updatedAt: nowPast(1200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).update({
      status: "FINISHED",
      year: 6,
      phase: "GAME_OVER",
      revision: 3,
      boardState: { json: "{\"round\":6,\"phase\":\"GAME_OVER\"}" },
      updatedAt: nowPast(1100),
    })
  );

  // Dead of Winter matchHistory record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("dow_match_1")
      .set({
        gameId: "dead_of_winter",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 6,
        rank: 1,
        playerCount: 3,
        completedBusinesses: 12,
        createdAt: nowPast(500),
      })
  );
});

test("Shelem (3-5P) online room, BIDDING creation, SHELEM_ACTION, phase progression, and matchHistory succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const shelemRoom = "SHLM05";

  // 1. Create Shelem online room in BIDDING phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(shelemRoom).set(
      makeRoomPayload({
        gameId: "shelem_classic",
        roomCode: shelemRoom,
        phase: "BIDDING",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(shelemRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(shelemRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "BIDDING",
      revision: 1,
      boardState: { stateJson: "{\"handNumber\":1,\"phase\":\"BIDDING\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits SHELEM_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(shelemRoom)
      .collection("actions")
      .doc("shlm_act_1")
      .set({
        roomId: shelemRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "SHELEM_ACTION",
        payload: { actionJson: JSON.stringify({ type: "bid", seat: 1, amount: 110 }) },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(shelemRoom)
      .collection("actions")
      .doc("shlm_bad_act")
      .set({
        roomId: shelemRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "SHELEM_CHEAT_ACTION",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(shelemRoom).get());

  // 4. Advance across all 3P/4P/5P Shelem phases -> MATCH_OVER & FINISHED
  const phases = [
    "PARTNER_SELECTION",
    "PARTNER_RESPONSE",
    "WIDOW_DISCARD",
    "SOLO_TRUMP",
    "PLAYING",
    "HAND_SCORING",
  ];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(shelemRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 50),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(shelemRoom).update({
      status: "FINISHED",
      year: 5,
      phase: "MATCH_OVER",
      revision: phases.length + 2,
      boardState: { stateJson: "{\"phase\":\"MATCH_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Shelem match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("shelem_match_1")
      .set({
        gameId: "shelem_classic",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 670,
        rank: 1,
        playerCount: 5,
        completedBusinesses: 0,
        createdAt: nowPast(400),
      })
  );
});

test("Hokm Royal (hokm_classic): online room lifecycle, HOKM_ACTION queue, Kot/Baam phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const hokmRoom = "HOKM04";

  // 1. Create Hokm online room in HAKEM_SELECTION phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hokmRoom).set(
      makeRoomPayload({
        gameId: "hokm_classic",
        roomCode: hokmRoom,
        phase: "HAKEM_SELECTION",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(hokmRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hokmRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "HAKEM_SELECTION",
      revision: 1,
      boardState: { stateJson: "{\"roundNumber\":1,\"phase\":\"HAKEM_SELECTION\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits HOKM_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(hokmRoom)
      .collection("actions")
      .doc("hokm_act_1")
      .set({
        roomId: hokmRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HOKM_ACTION",
        payload: { action: { type: "declare_trump", seat: 1, mode: "S" } },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(hokmRoom)
      .collection("actions")
      .doc("hokm_bad_act")
      .set({
        roomId: hokmRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HOKM_CHEAT_ACTION",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(hokmRoom).get());

  // 4. Advance across all Hokm phases (TRUMP_SELECTION, PLAYING, BAAM_DECISION, HAND_SUMMARY) -> MATCH_OVER
  const phases = [
    "TRUMP_SELECTION",
    "PLAYING",
    "BAAM_DECISION",
    "HAND_SUMMARY",
  ];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(hokmRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 50),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hokmRoom).update({
      status: "FINISHED",
      year: 3,
      phase: "MATCH_OVER",
      revision: phases.length + 2,
      boardState: { stateJson: "{\"phase\":\"MATCH_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Hokm match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("hokm_match_1")
      .set({
        gameId: "hokm_classic",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Team A",
        finalCash: 7,
        rank: 1,
        playerCount: 4,
        completedBusinesses: 0,
        createdAt: nowPast(400),
      })
  );

  // 6. Detailed Hokm career match history ledger (users/{uid}/hokmMatches/{matchId})
  const detailDocRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("hokmMatches")
    .doc("hokm_detail_1");
  await assertSucceeds(
    detailDocRef.set({
      matchId: "hokm_detail_1",
      mode: "ONLINE",
      wonMatch: true,
      localTeamScore: 7,
      opponentTeamScore: 2,
      targetScore: 7,
      handsPlayed: 4,
      handsWon: 3,
      tricksWon: 31,
      tricksLost: 16,
      kotWins: 1,
      hakemKotiWins: 1,
      baamWins: 0,
      recordJson: JSON.stringify({ matchId: "hokm_detail_1", wonMatch: true }),
      createdAt: nowPast(300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hokmMatches").get()
  );
  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hokmMatches").get()
  );
  // Update denied (immutable archive)
  await assertFails(
    detailDocRef.update({ kotWins: 5 })
  );
  // Mismatched matchId denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("hokmMatches")
      .doc("hokm_detail_bad")
      .set({
        matchId: "wrong_id",
        mode: "ONLINE",
        wonMatch: true,
        localTeamScore: 7,
        opponentTeamScore: 0,
        targetScore: 7,
        handsPlayed: 1,
        handsWon: 1,
        tricksWon: 13,
        tricksLost: 0,
        kotWins: 0,
        hakemKotiWins: 0,
        baamWins: 1,
        recordJson: "{}",
        createdAt: nowPast(200),
      })
  );
  // Owner delete allowed
  await assertSucceeds(detailDocRef.delete());
});

test("Hearts Royal (hearts_classic): online room lifecycle, HEARTS_ACTION queue, Passing & Moon phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const heartsRoom = "HRTS04";

  // 1. Create Hearts online room in PASSING phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(heartsRoom).set(
      makeRoomPayload({
        gameId: "hearts_classic",
        roomCode: heartsRoom,
        phase: "PASSING",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(heartsRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(heartsRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PASSING",
      revision: 1,
      boardState: { stateJson: "{\"roundNumber\":1,\"phase\":\"PASSING\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits HEARTS_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(heartsRoom)
      .collection("actions")
      .doc("hearts_act_1")
      .set({
        roomId: heartsRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HEARTS_ACTION",
        payload: { action: { kind: "SUBMIT_PASS", seat: 1, cardIds: ["S_Q", "S_K", "H_A"] } },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(heartsRoom)
      .collection("actions")
      .doc("hearts_bad_act")
      .set({
        roomId: heartsRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HEARTS_CHEAT_ACTION",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(heartsRoom).get());

  // 4. Advance across all Hearts phases (PLAYING, MOON_DECISION, HAND_SUMMARY) -> MATCH_OVER
  const phases = ["PLAYING", "MOON_DECISION", "HAND_SUMMARY"];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(heartsRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 50),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(heartsRoom).update({
      status: "FINISHED",
      year: 5,
      phase: "MATCH_OVER",
      revision: phases.length + 2,
      boardState: { stateJson: "{\"phase\":\"MATCH_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Hearts match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("hearts_match_1")
      .set({
        gameId: "hearts_classic",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 18,
        rank: 1,
        playerCount: 4,
        completedBusinesses: 0,
        createdAt: nowPast(400),
      })
  );
});

test("Haft Khabis Royal (haft_khabis): online room lifecycle, HAFT_KHABIS_ACTION queue, Suit/Target phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const hkRoom = "HK7702";

  // 1. Create Haft Khabis online room in PLAYING phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hkRoom).set(
      makeRoomPayload({
        gameId: "haft_khabis",
        roomCode: hkRoom,
        phase: "PLAYING",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(hkRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hkRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PLAYING",
      revision: 1,
      boardState: { stateJson: "{\"roundNumber\":1,\"phase\":\"PLAYING\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits HAFT_KHABIS_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(hkRoom)
      .collection("actions")
      .doc("hk_act_1")
      .set({
        roomId: hkRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HAFT_KHABIS_ACTION",
        payload: { action: { kind: "PLAY_CARD", seat: 1, cardId: "H_7" } },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(hkRoom)
      .collection("actions")
      .doc("hk_bad_act")
      .set({
        roomId: hkRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "HAFT_KHABIS_CHEAT",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(hkRoom).get());

  // 4. Advance across all Haft Khabis phases (CHOOSE_SUIT, CHOOSE_TARGET, PLAYING, ROUND_SUMMARY) -> MATCH_OVER
  const phases = ["CHOOSE_SUIT", "CHOOSE_TARGET", "PLAYING", "ROUND_SUMMARY"];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(hkRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 50),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hkRoom).update({
      status: "FINISHED",
      year: 2,
      phase: "MATCH_OVER",
      revision: phases.length + 2,
      boardState: { stateJson: "{\"phase\":\"MATCH_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Haft Khabis match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("hk_match_1")
      .set({
        gameId: "haft_khabis",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 0,
        rank: 1,
        playerCount: 5,
        completedBusinesses: 0,
        createdAt: nowPast(400),
      })
  );
});

test("Monopoly Classic (monopoly_classic): online room lifecycle, MONOPOLY_ACTION queue, phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const monoRoom = "MN4021";

  // 1. Create Monopoly Classic online room in ROLL_DICE phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(monoRoom).set(
      makeRoomPayload({
        gameId: "monopoly_classic",
        roomCode: monoRoom,
        phase: "ROLL_DICE",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(monoRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(monoRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "ROLL_DICE",
      revision: 1,
      boardState: { stateJson: "{\"turnNumber\":1,\"phase\":\"ROLL_DICE\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits MONOPOLY_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(monoRoom)
      .collection("actions")
      .doc("mono_act_1")
      .set({
        roomId: monoRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "MONOPOLY_ACTION",
        payload: { type: "ROLL_DICE", playerId: BOB_UID },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(monoRoom)
      .collection("actions")
      .doc("mono_bad_act")
      .set({
        roomId: monoRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "MONOPOLY_PRINT_MONEY",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(monoRoom).get());

  // 4. Advance across all Monopoly phases (RESOLVE_SPACE, AUCTION, MANAGE_TURN, DEBT_RECOVERY) -> GAME_OVER
  const phases = ["RESOLVE_SPACE", "AUCTION", "MANAGE_TURN", "DEBT_RECOVERY"];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(monoRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 50),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(monoRoom).update({
      status: "FINISHED",
      year: 24,
      phase: "GAME_OVER",
      revision: phases.length + 2,
      boardState: { stateJson: "{\"phase\":\"GAME_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Monopoly Classic match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("mono_match_1")
      .set({
        gameId: "monopoly_classic",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 3450,
        rank: 1,
        playerCount: 4,
        completedBusinesses: 2,
        createdAt: nowPast(400),
      })
  );
});

test("Dead of Winter extended online actions (repeat search, card request, panic, rest, scavenger gear) succeed for room members and reject outsiders/unknown types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const dowRoom = "DOW777";

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).set(
      makeRoomPayload({
        gameId: "dead_of_winter",
        roomCode: dowRoom,
        phase: "PLAYER_TURNS",
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(dowRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(dowRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PLAYER_TURNS",
      revision: 1,
      boardState: { dowStateJson: "{\"round\":1,\"phase\":\"PLAYER_TURNS\"}" },
      updatedAt: nowPast(1700),
    })
  );

  const extendedDowActions = [
    "DOW_REPEAT_SEARCH",
    "DOW_REQUEST_CARD",
    "DOW_RESPOND_CARD_REQUEST",
    "DOW_DRAW_PANIC_CARD",
    "DOW_RESOLVE_PANIC",
    "DOW_TOGGLE_REST",
    "DOW_DRAW_SCAVENGER_GEAR",
    "DOW_RESOLVE_SCAVENGER_GEAR",
  ];
  for (let i = 0; i < extendedDowActions.length; i++) {
    const actionType = extendedDowActions[i];
    await assertSucceeds(
      bobDb
        .collection("onlineRooms")
        .doc(dowRoom)
        .collection("actions")
        .doc(`dow_ext_${i + 1}`)
        .set({
          roomId: dowRoom,
          senderUid: BOB_UID,
          hostUid: ALICE_UID,
          memberUids: [ALICE_UID, BOB_UID],
          actionType,
          payload: { json: JSON.stringify({ senderId: BOB_UID, actionType }) },
          processed: false,
          createdAt: nowPast(1500 - i * 10),
          updatedAt: nowPast(1500 - i * 10),
        })
    );
  }

  // Invalid actionType and outsider write must still be rejected
  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(dowRoom)
      .collection("actions")
      .doc("dow_invalid_act")
      .set({
        roomId: dowRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "DOW_FORGE_WIN",
        payload: { json: "{}" },
        processed: false,
        createdAt: nowPast(1200),
        updatedAt: nowPast(1200),
      })
  );
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(dowRoom)
      .collection("actions")
      .doc("dow_outsider_act")
      .set({
        roomId: dowRoom,
        senderUid: CAROL_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "DOW_REQUEST_CARD",
        payload: { json: "{}" },
        processed: false,
        createdAt: nowPast(1200),
        updatedAt: nowPast(1200),
      })
  );
});

test("Catan Classic (catan_classic): online room lifecycle, CATAN_ACTION queue, phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const catanRoom = "CT1954";

  // 1. Create Catan Classic online room in SETUP_SETTLEMENT_1 phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(catanRoom).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode: catanRoom,
        phase: "SETUP_SETTLEMENT_1",
      })
    )
  );

  // 2. Bob joins lobby, Alice starts IN_PROGRESS match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(catanRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(catanRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "SETUP_SETTLEMENT_1",
      revision: 1,
      boardState: { stateJson: "{\"turnNumber\":1,\"phase\":\"SETUP_SETTLEMENT_1\"}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits CATAN_ACTION; unregistered action and outsider denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(catanRoom)
      .collection("actions")
      .doc("catan_act_1")
      .set({
        roomId: catanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "CATAN_ACTION",
        payload: { actionJson: "{\"type\":\"ROLL_DICE\",\"playerId\":\"bob\"}" },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(catanRoom)
      .collection("actions")
      .doc("catan_bad_act")
      .set({
        roomId: catanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "CATAN_GIVE_FREE_VP",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(catanRoom).get());

  // 4. Advance across all Catan turn phases -> GAME_OVER
  const phases = [
    "SETUP_ROAD_1",
    "SETUP_SETTLEMENT_2",
    "SETUP_ROAD_2",
    "PRE_ROLL",
    "GOLD_HARVEST_CHOICE",
    "DISCARD_SEVEN",
    "MOVE_ROBBER",
    "STEAL_CARD",
    "MAIN_TURN",
    "ROAD_BUILDING_FREE",
  ];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(catanRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { stateJson: JSON.stringify({ phase: phases[i] }) },
        updatedAt: nowPast(1300 - i * 40),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(catanRoom).update({
      status: "FINISHED",
      year: 18,
      phase: "GAME_OVER",
      revision: phases.length + 2,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 2,
      boardState: { stateJson: "{\"phase\":\"GAME_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Catan Classic match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("catan_match_1")
      .set({
        gameId: "catan_classic",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 10,
        rank: 1,
        playerCount: 5,
        completedBusinesses: 3,
        createdAt: nowPast(400),
      })
  );
});

test("Wingspan (wingspan): online room lifecycle, WINGSPAN_ACTION queue, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const wingspanRoom = "WS1955";

  // 1. Create Wingspan online room in PLAYING phase
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(wingspanRoom).set(
      makeRoomPayload({
        gameId: "wingspan",
        roomCode: wingspanRoom,
        phase: "PLAYING",
      })
    )
  );

  // 2. Bob joins the lobby, Alice starts the match
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(wingspanRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(wingspanRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PLAYING",
      revision: 1,
      boardState: { engine: "WINGSPAN_V1", stateJson: "{\"revision\":1,\"players\":[]}" },
      updatedAt: nowPast(1600),
    })
  );

  // 3. Seated member Bob submits WINGSPAN_ACTION; unknown action and outsider are denied
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(wingspanRoom)
      .collection("actions")
      .doc("wingspan_act_1")
      .set({
        roomId: wingspanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "WINGSPAN_ACTION",
        payload: { actionJson: "{\"type\":\"GAIN_FOOD\"}" },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(wingspanRoom)
      .collection("actions")
      .doc("wingspan_bad_act")
      .set({
        roomId: wingspanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "WINGSPAN_GIVE_FREE_VP",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(wingspanRoom).get());

  // 4. Heartbeat and reclaim actions are accepted; match finishes
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(wingspanRoom)
      .collection("actions")
      .doc("wingspan_heartbeat_1")
      .set({
        roomId: wingspanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "WINGSPAN_HEARTBEAT",
        payload: { ts: 1700000000000 },
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(wingspanRoom)
      .collection("actions")
      .doc("wingspan_reclaim_1")
      .set({
        roomId: wingspanRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "WINGSPAN_RECLAIM_SEAT",
        payload: { ts: 1700000000001 },
        processed: false,
        createdAt: nowPast(1250),
        updatedAt: nowPast(1250),
      })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(wingspanRoom).update({
      status: "FINISHED",
      year: 100,
      phase: "GAME_OVER",
      revision: 2,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 2,
      boardState: { engine: "WINGSPAN_V1", stateJson: "{\"revision\":2,\"phase\":\"GAME_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  // 5. Archiving a Wingspan match record succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("wingspan_match_1")
      .set({
        gameId: "wingspan",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 86,
        rank: 1,
        playerCount: 3,
        completedBusinesses: 8,
        createdAt: nowPast(400),
      })
  );
});

test("Power Grid (power_grid): online room lifecycle, POWERGRID_ACTION queue, phases, and match archive", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const powerGridRoom = "PG1956";

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(powerGridRoom).set(
      makeRoomPayload({
        gameId: "power_grid",
        roomCode: powerGridRoom,
        phase: "AUCTION",
      })
    )
  );

  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(powerGridRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1700),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(powerGridRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "AUCTION",
      revision: 1,
      boardState: { engine: "POWERGRID_V1", stateJson: "{\"revision\":1,\"phase\":\"AUCTION\"}" },
      updatedAt: nowPast(1600),
    })
  );

  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(powerGridRoom)
      .collection("actions")
      .doc("powergrid_act_1")
      .set({
        roomId: powerGridRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "POWERGRID_ACTION",
        payload: { actionJson: "{\"type\":\"PASS_AUCTION\",\"playerId\":\"bob\"}" },
        processed: false,
        createdAt: nowPast(1500),
        updatedAt: nowPast(1500),
      })
  );

  await assertFails(
    bobDb
      .collection("onlineRooms")
      .doc(powerGridRoom)
      .collection("actions")
      .doc("powergrid_bad_act")
      .set({
        roomId: powerGridRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "POWERGRID_GIVE_FREE_VP",
        payload: {},
        processed: false,
        createdAt: nowPast(1450),
        updatedAt: nowPast(1450),
      })
  );
  await assertFails(carolDb.collection("onlineRooms").doc(powerGridRoom).get());

  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(powerGridRoom)
      .collection("actions")
      .doc("powergrid_heartbeat_1")
      .set({
        roomId: powerGridRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "POWERGRID_HEARTBEAT",
        payload: { ts: 1700000000000 },
        processed: false,
        createdAt: nowPast(1300),
        updatedAt: nowPast(1300),
      })
  );
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(powerGridRoom)
      .collection("actions")
      .doc("powergrid_reclaim_1")
      .set({
        roomId: powerGridRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: "POWERGRID_RECLAIM_SEAT",
        payload: { ts: 1700000000001 },
        processed: false,
        createdAt: nowPast(1250),
        updatedAt: nowPast(1250),
      })
  );

  const phases = ["BUY_RESOURCES", "BUILD_NETWORK", "BUREAUCRACY", "AUCTION"];
  for (let i = 0; i < phases.length; i++) {
    await assertSucceeds(
      aliceDb.collection("onlineRooms").doc(powerGridRoom).update({
        phase: phases[i],
        revision: i + 2,
        boardState: { engine: "POWERGRID_V1", stateJson: JSON.stringify({ revision: i + 2, phase: phases[i] }) },
        updatedAt: nowPast(1100 - i * 40),
      })
    );
  }
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(powerGridRoom).update({
      status: "FINISHED",
      year: 12,
      phase: "GAME_OVER",
      revision: 8,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 2,
      boardState: { engine: "POWERGRID_V1", stateJson: "{\"revision\":8,\"phase\":\"GAME_OVER\"}" },
      updatedAt: nowPast(600),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matchHistory")
      .doc("powergrid_match_1")
      .set({
        gameId: "power_grid",
        mode: "ONLINE",
        playerName: "Alice",
        winnerName: "Alice",
        finalCash: 17,
        rank: 1,
        playerCount: 2,
        completedBusinesses: 17,
        createdAt: nowPast(400),
      })
  );
});

test("SEC-01: Forged friendship doc ID rejected and cannot bypass direct-call friend gate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // Attacker (Bob) + accomplice (Carol) try to forge a friendship doc at sorted(Alice, Bob) ID
  const forgedId = `${ALICE_UID}_${BOB_UID}`;
  await assertFails(
    bobDb.collection("friendships").doc(forgedId).set({
      memberUids: [BOB_UID, CAROL_UID],
      requesterUid: BOB_UID,
      recipientUid: CAROL_UID,
      requesterName: "Bob",
      requesterAvatarId: 1,
      recipientName: "Carol",
      recipientAvatarId: 2,
      status: "PENDING",
      createdAt: nowPast(1000),
      updatedAt: nowPast(1000),
    })
  );

  // Even if a corrupt ACCEPTED friendship doc existed at Alice_Bob with Bob+Carol members,
  // isAcceptedFriend MUST reject direct call initiation from Bob to Alice!
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("friendships").doc(forgedId).set({
      memberUids: [BOB_UID, CAROL_UID],
      requesterUid: BOB_UID,
      recipientUid: CAROL_UID,
      requesterName: "Bob",
      requesterAvatarId: 1,
      recipientName: "Carol",
      recipientAvatarId: 2,
      status: "ACCEPTED",
      createdAt: nowPast(2000),
      updatedAt: nowPast(1500),
    });
  });

  await assertFails(
    bobDb.collection("directCalls").doc("call_spoof_1").set({
      callId: "call_spoof_1",
      callerUid: BOB_UID,
      callerName: "Bob",
      callerAvatarId: 1,
      calleeUid: ALICE_UID,
      calleeName: "Alice",
      calleeAvatarId: 0,
      participantUids: [BOB_UID, ALICE_UID],
      status: "RINGING",
      endedByUid: "",
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );
});

test("SEC-02: Mission reward claims require assigned templateId and completed progress on dailyMissions/current", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const today = utcDayKey(0);
  const walletRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");

  // Seed initial missions where slot 0 (gh_play_any_game) has progress 0 < target 1
  await assertSucceeds(walletRef.set(makeInitialMissionsPayload(ALICE_UID)));

  // Attempting to claim uncompleted slot 0 -> REJECTED!
  const uncompletedBatch = aliceDb.batch();
  uncompletedBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(`${today}_slot0`),
    {
      userId: ALICE_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "gh_play_any_game",
      gameId: "all_games",
      missionTitle: "GuildHall Warm-Up",
      coinsAwarded: 75,
      createdAt: nowPast(400),
    }
  );
  uncompletedBatch.update(walletRef, {
    guildCoins: 75,
    totalMissionsCompleted: 1,
    lastRewardId: `${today}_slot0`,
    updatedAt: nowPast(400),
  });
  await assertFails(uncompletedBatch.commit());

  // Complete slot 0, then try to substitute a higher-paying templateId (gh_win_any_game = 175) -> REJECTED!
  await assertSucceeds(
    walletRef.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 75,
          progress: 1,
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
      updatedAt: nowPast(350),
    })
  );

  const swappedTemplateBatch = aliceDb.batch();
  swappedTemplateBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("missionRewards").doc(`${today}_slot0`),
    {
      userId: ALICE_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "gh_win_any_game",
      gameId: "all_games",
      missionTitle: "Swapped Reward",
      coinsAwarded: 175,
      createdAt: nowPast(300),
    }
  );
  swappedTemplateBatch.update(walletRef, {
    guildCoins: 175,
    totalMissionsCompleted: 1,
    lastRewardId: `${today}_slot0`,
    updatedAt: nowPast(300),
  });
  await assertFails(swappedTemplateBatch.commit());
});

test("SEC-03 & GAME-03: Anti-self-finish leaderboard receipts + all 10 games supported", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // 1. Host CANNOT jump a room directly from LOBBY -> FINISHED
  const lobbyRoom = "LOBB01";
  await assertSucceeds(aliceDb.collection("onlineRooms").doc(lobbyRoom).set(makeRoomPayload({ roomCode: lobbyRoom })));
  await assertFails(
    aliceDb.collection("onlineRooms").doc(lobbyRoom).update({
      status: "FINISHED",
      phase: "GAME_OVER",
      revision: 1,
      winnerUids: [ALICE_UID],
      updatedAt: nowPast(800),
    })
  );

  // 2. Solo 1-player room CANNOT mint competitive leaderboard receipt
  const soloRoom = "SOLO01";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(soloRoom).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode: soloRoom,
        memberUids: [ALICE_UID],
        status: "FINISHED",
        phase: "GAME_OVER",
        revision: 4,
        winnerUids: [ALICE_UID],
        finishedPlayerCount: 1,
      })
    );
  });
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(soloRoom).set({
      userId: ALICE_UID,
      roomId: soloRoom,
      gameId: "catan_classic",
      won: true,
      pointsAwarded: 90,
      createdAt: nowPast(700),
    })
  );

  // 3. Real 2P Catan room finishes with winnerUids=[ALICE_UID]:
  //    Bob (loser) CANNOT forge won=true or pointsAwarded=120!
  const catanWinRoom = "CATW01";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(catanWinRoom).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode: catanWinRoom,
        memberUids: [ALICE_UID, BOB_UID],
        roster: [
          { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
          { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
          { uid: "bot_1", name: "Bot 1", colorIndex: 2, isBot: true, ready: true },
          { uid: "bot_2", name: "Bot 2", colorIndex: 3, isBot: true, ready: true },
        ],
        status: "FINISHED",
        phase: "GAME_OVER",
        revision: 18,
        winnerUids: [ALICE_UID],
        finishedPlayerCount: 4,
      })
    );
  });

  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("onlineMatchReceipts").doc(catanWinRoom).set({
      userId: BOB_UID,
      roomId: catanWinRoom,
      gameId: "catan_classic",
      won: true,
      pointsAwarded: 110,
      createdAt: nowPast(600),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("onlineMatchReceipts").doc(catanWinRoom).set({
      userId: BOB_UID,
      roomId: catanWinRoom,
      gameId: "catan_classic",
      won: false,
      pointsAwarded: 120,
      createdAt: nowPast(600),
    })
  );

  // 4. Alice records a valid Catan win AND Bob records a valid Catan 2nd-place finish atomically!
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(catanWinRoom),
    {
      userId: ALICE_UID,
      roomId: catanWinRoom,
      gameId: "catan_classic",
      won: true,
      pointsAwarded: 110,
      createdAt: nowPast(500),
    }
  );
  aliceBatch.set(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 2,
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 110,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    marsWins: 0,
    marsMatches: 0,
    marsPoints: 0,
    gameWins: { catan_classic: 1 },
    gameMatches: { catan_classic: 1 },
    gamePoints: { catan_classic: 110 },
    lastMatchRoomId: catanWinRoom,
    updatedAt: nowPast(500),
  });
  await assertSucceeds(aliceBatch.commit());

  const bobBatch = bobDb.batch();
  bobBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("onlineMatchReceipts").doc(catanWinRoom),
    {
      userId: BOB_UID,
      roomId: catanWinRoom,
      gameId: "catan_classic",
      won: false,
      pointsAwarded: 35,
      createdAt: nowPast(450),
    }
  );
  bobBatch.set(bobDb.collection("leaderboard").doc(BOB_UID), {
    uid: BOB_UID,
    displayName: "Bob",
    avatarId: 3,
    totalOnlineWins: 0,
    totalOnlineMatches: 1,
    ratingPoints: 35,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    marsWins: 0,
    marsMatches: 0,
    marsPoints: 0,
    gameWins: { catan_classic: 0 },
    gameMatches: { catan_classic: 1 },
    gamePoints: { catan_classic: 35 },
    lastMatchRoomId: catanWinRoom,
    updatedAt: nowPast(450),
  });
  await assertSucceeds(bobBatch.commit());
});

test("GAME-01 & GAME-04: privateSeats owner-only read / host-only write + 6-game disconnect actions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const hokmRoom = "HOKM99";

  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hokmRoom).set(
      makeRoomPayload({
        gameId: "hokm_classic",
        roomCode: hokmRoom,
        phase: "HAKEM_SELECTION",
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(hokmRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(hokmRoom).update({
      status: "IN_PROGRESS",
      year: 1,
      phase: "PLAYING",
      revision: 1,
      boardState: { stateJson: "{\"redacted\":true}" },
      updatedAt: nowPast(1400),
    })
  );

  // Host writes Bob's private seat doc & Alice's private seat doc
  const bobSeatRef = aliceDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(BOB_UID);
  const aliceSeatRef = aliceDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(ALICE_UID);
  await assertSucceeds(
    bobSeatRef.set({
      roomId: hokmRoom,
      seatUid: BOB_UID,
      gameId: "hokm_classic",
      revision: 1,
      payload: { stateJson: "{\"viewerHand\":[\"AS\",\"KH\"]}" },
      updatedAt: nowPast(1300),
    })
  );
  await assertSucceeds(
    aliceSeatRef.set({
      roomId: hokmRoom,
      seatUid: ALICE_UID,
      gameId: "hokm_classic",
      revision: 1,
      payload: { stateJson: "{\"viewerHand\":[\"AD\",\"KC\"]}" },
      updatedAt: nowPast(1300),
    })
  );

  // Bob CAN read his own privateSeat doc
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(BOB_UID).get()
  );
  // Bob CANNOT read Alice's privateSeat doc, CANNOT list privateSeats, and CANNOT write privateSeats!
  await assertFails(
    bobDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").get()
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(BOB_UID).set({
      roomId: hokmRoom,
      seatUid: BOB_UID,
      gameId: "hokm_classic",
      revision: 2,
      payload: { hacked: true },
      updatedAt: nowPast(1200),
    })
  );
  // Outsider Carol CANNOT read Bob's privateSeat doc
  await assertFails(
    carolDb.collection("onlineRooms").doc(hokmRoom).collection("privateSeats").doc(BOB_UID).get()
  );

  // 6-game disconnect/heartbeat/reclaim actions accepted
  const disconnectActions = [
    "HOKM_HEARTBEAT",
    "HOKM_DISCONNECT",
    "HOKM_RECLAIM_SEAT",
    "SHELEM_HEARTBEAT",
    "HEARTS_DISCONNECT",
    "HAFT_KHABIS_RECLAIM_SEAT",
    "MONOPOLY_HEARTBEAT",
    "CATAN_RECLAIM_SEAT",
  ];
  for (let i = 0; i < disconnectActions.length; i++) {
    await assertSucceeds(
      bobDb.collection("onlineRooms").doc(hokmRoom).collection("actions").doc(`disc_${i}`).set({
        roomId: hokmRoom,
        senderUid: BOB_UID,
        hostUid: ALICE_UID,
        memberUids: [ALICE_UID, BOB_UID],
        actionType: disconnectActions[i],
        payload: { seatIndex: 1 },
        processed: false,
        createdAt: nowPast(1000 - i * 10),
        updatedAt: nowPast(1000 - i * 10),
      })
    );
  }
});

test("SEC-02 & SEC-03 hardening: Mission slot bounds/unclaim lock + terminal game-over phase on FINISHED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const walletRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyMissions").doc("current");

  // 1. Seed valid daily mission wallet with slot 0 claimed and rerollCount = 1
  await assertSucceeds(
    walletRef.set(
      makeInitialMissionsPayload(ALICE_UID, {
        rerollCount: 1,
        missions: [
          {
            templateId: "gh_play_any_game",
            gameId: "all_games",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 75,
            progress: 1,
            claimed: true,
          },
        ],
      })
    )
  );

  // 2. Reject progress > target
  await assertFails(
    walletRef.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 75,
          progress: 2,
          claimed: true,
        },
      ],
      updatedAt: nowPast(900),
    })
  );

  // 3. Reject forged coinReward or daily_chest_bonus masquerading as a mission slot
  await assertFails(
    walletRef.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 75,
          progress: 1,
          claimed: true,
        },
        {
          templateId: "daily_chest_bonus",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 100,
          progress: 1,
          claimed: false,
        },
      ],
      updatedAt: nowPast(850),
    })
  );

  // 4. Reject same-day un-claim (claimed: true -> false)
  await assertFails(
    walletRef.update({
      missions: [
        {
          templateId: "gh_play_any_game",
          gameId: "all_games",
          objectiveType: "PLAY_MATCH",
          target: 1,
          coinReward: 75,
          progress: 1,
          claimed: false,
        },
      ],
      updatedAt: nowPast(800),
    })
  );

  // 5. Reject same-day rerollCount reset (1 -> 0)
  await assertFails(
    walletRef.update({
      rerollCount: 0,
      updatedAt: nowPast(750),
    })
  );

  // 6. Online room CANNOT transition IN_PROGRESS -> FINISHED in a non-terminal phase or without revision advance
  const roomCode = "TERM01";
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({
        gameId: "hokm_classic",
        roomCode,
        phase: "HAKEM_SELECTION",
      })
    )
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      status: "IN_PROGRESS",
      phase: "PLAYING",
      revision: 1,
      updatedAt: nowPast(700),
    })
  );
  // Premature non-terminal phase PLAYING + FINISHED -> REJECTED
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      status: "FINISHED",
      phase: "PLAYING",
      revision: 2,
      winnerUids: [ALICE_UID],
      updatedAt: nowPast(650),
    })
  );
  // Same revision (1 -> 1) + FINISHED -> REJECTED
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      status: "FINISHED",
      phase: "MATCH_OVER",
      revision: 1,
      winnerUids: [ALICE_UID],
      updatedAt: nowPast(640),
    })
  );
  // Valid IN_PROGRESS -> FINISHED with revision advance & MATCH_OVER -> SUCCEEDS
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      status: "FINISHED",
      phase: "MATCH_OVER",
      revision: 2,
      winnerUids: [ALICE_UID],
      updatedAt: nowPast(600),
    })
  );

  // 7. Seeded FINISHED room with non-terminal phase cannot mint an onlineMatchReceipt
  const badFinRoom = "BFIN01";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(badFinRoom).set(
      makeRoomPayload({
        gameId: "hokm_classic",
        roomCode: badFinRoom,
        memberUids: [ALICE_UID, BOB_UID],
        status: "FINISHED",
        phase: "PLAYING",
        revision: 4,
        winnerUids: [ALICE_UID],
      })
    );
  });
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(badFinRoom).set({
      userId: ALICE_UID,
      roomId: badFinRoom,
      gameId: "hokm_classic",
      won: true,
      pointsAwarded: 90,
      createdAt: nowPast(550),
    })
  );
});

test("Online Room Chat Messages (SEC-13): member access, anti-spoofing, immutability, and cleanup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const roomCode = "CHAT01";
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode,
        phase: "SETUP_SETTLEMENT_1",
      })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(450),
    })
  );

  const aliceMsgRef = aliceDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_1");
  const bobMsgRef = bobDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_2");
  const carolMsgRef = carolDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_3");

  // 1. Valid member messages SUCCEED
  await assertSucceeds(
    aliceMsgRef.set({
      roomId: roomCode,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderAvatarId: 0,
      text: "Good luck everyone!",
      createdAt: nowPast(400),
    })
  );
  await assertSucceeds(
    bobMsgRef.set({
      roomId: roomCode,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderAvatarId: 1,
      text: "Ready to trade sheep for ore.",
      createdAt: nowPast(350),
    })
  );

  // 2. Members can get and list (with limit <= 100); unbounded or >100 list REJECTED
  await assertSucceeds(bobDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_1").get());
  await assertSucceeds(bobDb.collection("onlineRooms").doc(roomCode).collection("messages").limit(50).get());
  await assertFails(bobDb.collection("onlineRooms").doc(roomCode).collection("messages").get());
  await assertFails(bobDb.collection("onlineRooms").doc(roomCode).collection("messages").limit(101).get());

  // 3. Non-member (Carol) CANNOT read, list, or create messages
  await assertFails(carolDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_1").get());
  await assertFails(carolDb.collection("onlineRooms").doc(roomCode).collection("messages").limit(20).get());
  await assertFails(
    carolMsgRef.set({
      roomId: roomCode,
      senderUid: CAROL_UID,
      senderName: "Carol",
      senderAvatarId: 2,
      text: "Sneaking into room chat",
      createdAt: nowPast(300),
    })
  );

  // 4. Forged senderUid or mismatched roomId REJECTED
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_spoof").set({
      roomId: roomCode,
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderAvatarId: 0,
      text: "Impersonating host",
      createdAt: nowPast(250),
    })
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_badroom").set({
      roomId: "OTHER1",
      senderUid: BOB_UID,
      senderName: "Bob",
      senderAvatarId: 1,
      text: "Wrong roomId",
      createdAt: nowPast(250),
    })
  );

  // 5. Messages are immutable (updates always REJECTED even by sender/host)
  await assertFails(aliceMsgRef.update({ text: "Edited after sending" }));
  await assertFails(bobMsgRef.update({ text: "Edited by Bob" }));

  // 6. Delete: non-host member CANNOT delete host's message; sender can delete own; host can moderate
  await assertFails(bobDb.collection("onlineRooms").doc(roomCode).collection("messages").doc("msg_1").delete());
  await assertSucceeds(bobMsgRef.delete());
  await assertSucceeds(aliceMsgRef.delete());
});

// ============================================================================
// 32. SEC-01 Hardening: Extended-game leaderboard maps strictly validated
// ============================================================================
test("32. Leaderboard extended game maps block poisoning on create and receipt update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // 1. Zero-stat create attempting to poison gamePoints/gameMatches is REJECTED
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      avatarId: 1,
      totalOnlineWins: 0,
      totalOnlineMatches: 0,
      ratingPoints: 0,
      riskWins: 0,
      riskMatches: 0,
      riskPoints: 0,
      chinatownWins: 0,
      chinatownMatches: 0,
      chinatownPoints: 0,
      gameWins: { monopoly_classic: 1 },
      gameMatches: { monopoly_classic: 1 },
      gamePoints: { monopoly_classic: 999999 },
      updatedAt: nowPast(500),
    })
  );

  // 2. Zero-stat create with unknown map key is REJECTED
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      avatarId: 1,
      totalOnlineWins: 0,
      totalOnlineMatches: 0,
      ratingPoints: 0,
      riskWins: 0,
      riskMatches: 0,
      riskPoints: 0,
      chinatownWins: 0,
      chinatownMatches: 0,
      chinatownPoints: 0,
      gamePoints: { fake_game_id: 0 },
      updatedAt: nowPast(500),
    })
  );

  // 3. Clean zero-stat create SUCCEEDS
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      avatarId: 1,
      totalOnlineWins: 0,
      totalOnlineMatches: 0,
      ratingPoints: 0,
      riskWins: 0,
      riskMatches: 0,
      riskPoints: 0,
      chinatownWins: 0,
      chinatownMatches: 0,
      chinatownPoints: 0,
      gameWins: {},
      gameMatches: {},
      gamePoints: {},
      updatedAt: nowPast(450),
    })
  );

  // Seed a finished Monopoly room with Alice & Bob
  const roomCode = "SEC1MN";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("onlineRooms").doc(roomCode).set({
      roomCode,
      gameId: "monopoly_classic",
      hostUid: ALICE_UID,
      hostName: "Alice",
      status: "FINISHED",
      phase: "GAME_OVER",
      year: 1,
      revision: 12,
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 4,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: "bot_mn_1", name: "Bot 1", colorIndex: 2, ready: true, isBot: true },
        { uid: "bot_mn_2", name: "Bot 2", colorIndex: 3, ready: true, isBot: true },
      ],
      updatedAt: nowPast(300),
    });
  });

  // 4. Receipt update for monopoly_classic that ALSO mutates catan_classic is REJECTED
  const badBatch = aliceDb.batch();
  badBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(roomCode),
    {
      userId: ALICE_UID,
      roomId: roomCode,
      gameId: "monopoly_classic",
      won: true,
      pointsAwarded: 100,
      createdAt: nowPast(200),
    }
  );
  badBatch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 1,
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 100,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    gameWins: { monopoly_classic: 1 },
    gameMatches: { monopoly_classic: 1 },
    gamePoints: { monopoly_classic: 100, catan_classic: 5000 },
    lastMatchRoomId: roomCode,
    updatedAt: nowPast(200),
  });
  await assertFails(badBatch.commit());

  // 5. Legitimate monopoly_classic receipt update SUCCEEDS
  const goodBatch = aliceDb.batch();
  goodBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(roomCode),
    {
      userId: ALICE_UID,
      roomId: roomCode,
      gameId: "monopoly_classic",
      won: true,
      pointsAwarded: 100,
      createdAt: nowPast(150),
    }
  );
  goodBatch.update(aliceDb.collection("leaderboard").doc(ALICE_UID), {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 1,
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 100,
    riskWins: 0,
    riskMatches: 0,
    riskPoints: 0,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    gameWins: { monopoly_classic: 1 },
    gameMatches: { monopoly_classic: 1 },
    gamePoints: { monopoly_classic: 100 },
    lastMatchRoomId: roomCode,
    updatedAt: nowPast(150),
  });
  await assertSucceeds(goodBatch.commit());
});

// ============================================================================
// 33. SEC-03 / SEC-04 / SEC-06 / SEC-09: Host-only actions, privateVoice,
//     per-game room caps, and extended leaderboard value validation
// ============================================================================
test("33. Host-only action reads, privateVoice isolation, per-game caps, and extended leaderboard bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const daveUid = "user_dave_004";
  const eveUid = "user_eve_005";
  const eveDb = testEnv.authenticatedContext(eveUid).firestore();

  // --- SEC-03 & SEC-04: 3-player in-progress room (Alice host, Bob, Carol) ---
  const roomId = "SEC34R";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(roomId).set({
      gameId: "chinatown_1965",
      roomCode: roomId,
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
      ],
      status: "IN_PROGRESS",
      year: 1,
      phase: "DEAL_LOTS",
      revision: 1,
      boardState: { started: true },
      createdAt: nowPast(3000),
      updatedAt: nowPast(1000),
    });
  });

  // Bob submits a hidden-info action
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomId).collection("actions").doc("sec3_act").set({
      roomId,
      senderUid: BOB_UID,
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      actionType: "KEEP_LOTS",
      payload: { keptLotIds: [11, 22] },
      processed: false,
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );

  // SEC-03: Non-host Carol & Bob CANNOT read/list /actions
  await assertFails(
    carolDb.collection("onlineRooms").doc(roomId).collection("actions").doc("sec3_act").get()
  );
  await assertFails(
    carolDb.collection("onlineRooms").doc(roomId).collection("actions").where("memberUids", "array-contains", CAROL_UID).get()
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomId).collection("actions").doc("sec3_act").get()
  );
  // SEC-03: Host Alice CAN get and list /actions using where("hostUid", "==", ALICE_UID)
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomId).collection("actions").doc("sec3_act").get()
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomId).collection("actions").where("hostUid", "==", ALICE_UID).get()
  );

  // SEC-04: Public voicePackets rejects private packets
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomId).collection("voicePackets").doc("vp_priv_bad").set({
      roomId,
      senderUid: ALICE_UID,
      packetType: "AUDIO",
      isPrivate: true,
      targetUid: BOB_UID,
      seq: 1,
      payload: "AQIDBA==",
      createdAt: nowPast(300),
    })
  );

  // SEC-04: Private voice packet written to privateVoice/{BOB_UID}/packets
  const privRef = aliceDb
    .collection("onlineRooms")
    .doc(roomId)
    .collection("privateVoice")
    .doc(BOB_UID)
    .collection("packets")
    .doc("pv_1");
  await assertSucceeds(
    privRef.set({
      roomId,
      senderUid: ALICE_UID,
      packetType: "AUDIO",
      isPrivate: true,
      targetUid: BOB_UID,
      seq: 1,
      payload: "AQIDBA==",
      createdAt: nowPast(250),
    })
  );
  // Recipient Bob CAN read/list his own privateVoice inbox
  await assertSucceeds(
    bobDb
      .collection("onlineRooms")
      .doc(roomId)
      .collection("privateVoice")
      .doc(BOB_UID)
      .collection("packets")
      .orderBy("createdAt", "desc")
      .limit(40)
      .get()
  );
  // Third-party room member Carol CANNOT read/list Bob's privateVoice inbox
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(roomId)
      .collection("privateVoice")
      .doc(BOB_UID)
      .collection("packets")
      .doc("pv_1")
      .get()
  );
  await assertFails(
    carolDb
      .collection("onlineRooms")
      .doc(roomId)
      .collection("privateVoice")
      .doc(BOB_UID)
      .collection("packets")
      .limit(20)
      .get()
  );
  // Sender Alice CAN prune her own private packet after send
  await assertSucceeds(privRef.delete());

  // --- SEC-06: 4-player Hokm room rejects 5th joiner ---
  const hokmFull = "HOKM4F";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(hokmFull).set({
      gameId: "hokm_classic",
      roomCode: hokmFull,
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID, daveUid],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID, daveUid],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
        { uid: daveUid, name: "Dave", colorIndex: 3, ready: true },
      ],
      status: "LOBBY",
      year: 1,
      phase: "HAKEM_SELECTION",
      revision: 0,
      boardState: {},
      createdAt: nowPast(2000),
      updatedAt: nowPast(1000),
    });
  });
  await assertFails(eveDb.collection("onlineRooms").doc(hokmFull).get());
  await assertFails(
    eveDb.collection("onlineRooms").doc(hokmFull).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID, daveUid, eveUid],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID, daveUid, eveUid],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
        { uid: daveUid, name: "Dave", colorIndex: 3, ready: true },
        { uid: eveUid, name: "Eve", colorIndex: 4, ready: true },
      ],
      updatedAt: nowPast(200),
    })
  );

  // --- SEC-09: Non-integer / negative extended leaderboard map values rejected ---
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      avatarId: 2,
      totalOnlineWins: 0,
      totalOnlineMatches: 0,
      ratingPoints: 0,
      riskWins: 0,
      riskMatches: 0,
      riskPoints: 0,
      chinatownWins: 0,
      chinatownMatches: 0,
      chinatownPoints: 0,
      gamePoints: { catan_classic: "hacked" },
      updatedAt: nowPast(100),
    })
  );
});

test("34. SEC-04 & SEC-11: Join/Leave emptySince anti-deletion bypass and 4-5 slot mission validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const roomCode = "SEC04A";
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({ roomCode })
    )
  );

  // SEC-04: Joiner Bob CANNOT clear activeMemberUids or backdate emptySince to delete Alice's room
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [],
      emptySince: nowPast(120_000),
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(500),
    })
  );
  // SEC-04: Joiner Bob CANNOT omit himself from activeMemberUids
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(500),
    })
  );

  // Valid Join by Bob succeeds
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(400),
    })
  );

  // SEC-04: Leaving member Bob CANNOT leave himself in activeMemberUids or set backdated emptySince when emptying room
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID],
      activeMemberUids: [],
      emptySince: nowPast(120_000),
      roster: [{ uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true }],
      updatedAt: nowPast(300),
    })
  );

  // Valid Leave by Bob succeeds (Alice stays active -> emptySince remains null)
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID],
      activeMemberUids: [ALICE_UID],
      emptySince: null,
      roster: [{ uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true }],
      updatedAt: nowPast(200),
    })
  );

  // SEC-11: Daily missions with malformed slot index 3 or 4 are rejected
  const badMissions = makeInitialMissionsPayload(BOB_UID);
  badMissions.missions = [
    ...badMissions.missions,
    { templateId: "", titleEn: "", progress: -5, target: 0, rewardCoins: 99999, claimed: false },
  ];
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("dailyMissions").doc("current").set(badMissions)
  );
});

test("35. SEC-04 & SEC-09: Self-only non-host lobby roster updates, seat schema validation, and claimed mission slot 3-4 preservation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const roomCode = "SEC04B";
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({ roomCode })
    )
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: false },
      ],
      updatedAt: nowPast(900),
    })
  );

  // SEC-04: Non-host Bob CANNOT modify host Alice's roster entry in Action 3
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { uid: ALICE_UID, name: "HackedAlice", colorIndex: 0, ready: false },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(700),
    })
  );

  // SEC-04: Non-host Bob CANNOT spoof his own uid or flip isBot in Action 3
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true, isBot: true },
      ],
      updatedAt: nowPast(650),
    })
  );

  // SEC-04: Non-host Bob CAN update his own ready/color/prepRequest fields while leaving Alice untouched
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        {
          uid: BOB_UID,
          name: "Bob",
          colorIndex: 2,
          ready: true,
          prepReqNonce: "n1",
          prepReqType: "PICK_COLOR",
          prepReqColor: 2,
        },
      ],
      updatedAt: nowPast(600),
    })
  );

  // SEC-04: Malformed roster entry (empty name / invalid colorIndex) is rejected
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { uid: ALICE_UID, name: "", colorIndex: 99, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 2, ready: true },
      ],
      updatedAt: nowPast(550),
    })
  );

  // SEC-09: Claimed mission slots 3 and 4 cannot be un-claimed or swapped on same day
  const fiveSlotMissions = makeInitialMissionsPayload(BOB_UID);
  fiveSlotMissions.missions = [
    ...fiveSlotMissions.missions,
    {
      templateId: "dow_play_1_match",
      gameId: "dead_of_winter",
      objectiveType: "PLAY_MATCH",
      target: 1,
      coinReward: 115,
      progress: 1,
      claimed: true,
    },
    {
      templateId: "shelem_play_1_match",
      gameId: "shelem_classic",
      objectiveType: "PLAY_MATCH",
      target: 1,
      coinReward: 70,
      progress: 1,
      claimed: true,
    },
  ];
  const missionRef = bobDb
    .collection("users")
    .doc(BOB_UID)
    .collection("dailyMissions")
    .doc("current");
  await assertSucceeds(missionRef.set(fiveSlotMissions));

  // Attempting to reset claimed slot 4 to unclaimed on the same day is rejected
  const tamperedSlot4 = {
    ...fiveSlotMissions,
    missions: fiveSlotMissions.missions.map((m, i) =>
      i === 4 ? { ...m, claimed: false } : m
    ),
    updatedAt: nowPast(300),
  };
  await assertFails(missionRef.update(tamperedSlot4));

  // Attempting to swap templateId of claimed slot 3 on the same day is rejected
  const swappedSlot3 = {
    ...fiveSlotMissions,
    missions: fiveSlotMissions.missions.map((m, i) =>
      i === 3 ? { ...m, templateId: "other_template" } : m
    ),
    updatedAt: nowPast(250),
  };
  await assertFails(missionRef.update(swappedSlot3));
});

test("36. SEC-03, SEC-07, SEC-08, SEC-10 & SEC-15: Host kick membership revocation, full roster validation, monotone dayKey, player-count leaderboard cap, and friend-only invites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // 1. SEC-07: Join cannot tamper with existing host roster seat; Leave cannot tamper with remaining seats; middle seat is validated
  const roomCode = "SEC36A";
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({ roomCode })
    )
  );
  // Joiner Bob tampering with Alice's seat -> REJECTED
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "TamperedHost", colorIndex: 0, ready: false },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(900),
    })
  );
  // Valid join by Bob
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
      ],
      updatedAt: nowPast(850),
    })
  );
  // Valid join by Carol
  await assertSucceeds(
    carolDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
      ],
      updatedAt: nowPast(800),
    })
  );
  // Middle roster seat (index 1) malformed -> REJECTED
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: BOB_UID, name: "", colorIndex: 99, ready: true, isBot: "yes" },
        { uid: CAROL_UID, name: "Carol", colorIndex: 2, ready: true },
      ],
      updatedAt: nowPast(750),
    })
  );
  // Leaving member Bob tampering with Carol's seat -> REJECTED
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, CAROL_UID],
      emptySince: null,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
        { uid: CAROL_UID, name: "TamperedCarol", colorIndex: 2, ready: false },
      ],
      updatedAt: nowPast(700),
    })
  );

  // 2. SEC-03: Host starts game, then kicks Bob during IN_PROGRESS (atomically removes Bob from memberUids/activeMemberUids & deletes privateSeat)
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      status: "IN_PROGRESS",
      revision: 1,
      updatedAt: nowPast(650),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).collection("privateSeats").doc(BOB_UID).set({
      roomId: roomCode,
      seatUid: BOB_UID,
      gameId: "chinatown_1965",
      revision: 1,
      payload: { secret: "hand" },
      updatedAt: nowPast(640),
    })
  );
  // Host cannot kick self
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [BOB_UID, CAROL_UID],
      activeMemberUids: [BOB_UID, CAROL_UID],
      revision: 2,
      updatedAt: nowPast(620),
    })
  );
  // Host kicks Bob atomically
  const kickBatch = aliceDb.batch();
  kickBatch.update(aliceDb.collection("onlineRooms").doc(roomCode), {
    memberUids: [ALICE_UID, CAROL_UID],
    activeMemberUids: [ALICE_UID, CAROL_UID],
    revision: 2,
    updatedAt: nowPast(600),
  });
  kickBatch.delete(
    aliceDb.collection("onlineRooms").doc(roomCode).collection("privateSeats").doc(BOB_UID)
  );
  await assertSucceeds(kickBatch.commit());
  // Kicked Bob can no longer submit actions or read private seat
  await assertFails(
    bobDb.collection("onlineRooms").doc(roomCode).collection("actions").doc("kicked_act").set({
      roomId: roomCode,
      senderUid: BOB_UID,
      hostUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      actionType: "CHINATOWN_ACTION",
      payload: {},
      processed: false,
      createdAt: nowPast(550),
      updatedAt: nowPast(550),
    })
  );

  // 3. SEC-08: Arbitrary dayKey flip cannot wipe claimed mission slots or rerollCount, and target > 500 is rejected
  const walletRef = carolDb.collection("users").doc(CAROL_UID).collection("dailyMissions").doc("current");
  const initialMissions = makeInitialMissionsPayload(CAROL_UID);
  initialMissions.missions[0] = { ...initialMissions.missions[0], progress: 1, claimed: true };
  initialMissions.rerollCount = 1;
  await assertSucceeds(walletRef.set(initialMissions));
  // Backwards / arbitrary dayKey flip to reset claimed slot & rerollCount -> REJECTED
  await assertFails(
    walletRef.update({
      dayKey: "2020-01-01",
      rerollCount: 0,
      missions: initialMissions.missions.map((m) => ({ ...m, progress: 0, claimed: false })),
      updatedAt: nowPast(400),
    })
  );
  // Target > 500 -> REJECTED
  await assertFails(
    walletRef.update({
      missions: initialMissions.missions.map((m, idx) =>
        idx === 1 ? { ...m, target: 9999, progress: 0 } : m
      ),
      updatedAt: nowPast(350),
    })
  );

  // 4. SEC-10: 2-player FINISHED room winner CANNOT claim 150 points (max for 2P is 70)
  const twoPRoom = "SEC2P1";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(twoPRoom).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: twoPRoom,
        memberUids: [ALICE_UID, CAROL_UID],
        activeMemberUids: [ALICE_UID, CAROL_UID],
        status: "FINISHED",
        phase: "GAME_OVER",
        revision: 10,
        winnerUids: [ALICE_UID],
        finishedPlayerCount: 2,
      })
    );
  });
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(twoPRoom).set({
      userId: ALICE_UID,
      roomId: twoPRoom,
      gameId: "risk_world",
      won: true,
      pointsAwarded: 150,
      createdAt: nowPast(300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("onlineMatchReceipts").doc(twoPRoom).set({
      userId: ALICE_UID,
      roomId: twoPRoom,
      gameId: "risk_world",
      won: true,
      pointsAwarded: 70,
      createdAt: nowPast(250),
    })
  );

  // 5. SEC-15: Room invite between non-friends is REJECTED; accepted friends SUCCEED
  await assertFails(
    carolDb.collection("roomInvites").doc("inv_stranger").set({
      senderUid: CAROL_UID,
      senderName: "Carol",
      senderAvatarId: 2,
      recipientUid: BOB_UID,
      participantUids: [CAROL_UID, BOB_UID],
      roomCode: roomCode,
      gameId: "chinatown_1965",
      status: "PENDING",
      createdAt: nowPast(200),
      updatedAt: nowPast(200),
    })
  );
  await seedAcceptedFriendship(CAROL_UID, BOB_UID);
  await assertSucceeds(
    carolDb.collection("roomInvites").doc("inv_friend_ok").set({
      senderUid: CAROL_UID,
      senderName: "Carol",
      senderAvatarId: 2,
      recipientUid: BOB_UID,
      participantUids: [CAROL_UID, BOB_UID],
      roomCode: roomCode,
      gameId: "chinatown_1965",
      status: "PENDING",
      createdAt: nowPast(150),
      updatedAt: nowPast(150),
    })
  );
});








test("39. Pass-12 Hardening: SEC-02 finishedPlayerCount bound, SEC-03 unrerolled slot immutability & UTC create, SEC-04 strict roster order & prep-ready leave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // 1. SEC-02: Host CANNOT inflate finishedPlayerCount=6 on a 2-seat Risk match
  const r2Code = "RSK2P9";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(r2Code).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: r2Code,
        memberUids: [ALICE_UID, BOB_UID],
        activeMemberUids: [ALICE_UID, BOB_UID],
        roster: [
          { uid: ALICE_UID, name: "Alice", colorIndex: 0, ready: true },
          { uid: BOB_UID, name: "Bob", colorIndex: 1, ready: true },
        ],
        status: "IN_PROGRESS",
        phase: "REINFORCE",
        revision: 5,
      })
    );
  });
  await assertFails(
    aliceDb.collection("onlineRooms").doc(r2Code).update({
      status: "FINISHED",
      phase: "GAME_OVER",
      revision: 6,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 6,
      updatedAt: nowPast(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(r2Code).update({
      status: "FINISHED",
      phase: "GAME_OVER",
      revision: 6,
      winnerUids: [ALICE_UID],
      finishedPlayerCount: 2,
      updatedAt: nowPast(450),
    })
  );

  // 2. SEC-03: Daily mission wallet rejects non-UTC dayKey create and same-day unrerolled slot rewrite
  const bobWallet = bobDb.collection("users").doc(BOB_UID).collection("dailyMissions").doc("current");
  await assertFails(
    bobWallet.set(makeInitialMissionsPayload(BOB_UID, { dayKey: "2020-01-01" }))
  );
  const validWallet = makeInitialMissionsPayload(BOB_UID);
  await assertSucceeds(bobWallet.set(validWallet));

  const tamperedSlots = validWallet.missions.map((m, idx) =>
    idx === 1
      ? { ...m, templateId: "ct_win_1_match", target: 1, coinReward: 160, progress: 1 }
      : m
  );
  await assertFails(
    bobWallet.update({
      missions: tamperedSlots,
      updatedAt: nowPast(300),
    })
  );
  // SEC-03: Even with rerollCount=1, a replaced slot CANNOT arrive pre-completed (progress > 0)
  await assertFails(
    bobWallet.update({
      rerollCount: 1,
      missions: tamperedSlots,
      updatedAt: nowPast(275),
    })
  );
  const legitimateRerollSlots = validWallet.missions.map((m, idx) =>
    idx === 1
      ? {
          ...m,
          templateId: "ct_win_1_match",
          gameId: "chinatown_1965",
          objectiveType: "WIN_MATCH",
          target: 1,
          coinReward: 160,
          progress: 0,
          claimed: false,
        }
      : m
  );
  await assertSucceeds(
    bobWallet.update({
      rerollCount: 1,
      missions: legitimateRerollSlots,
      updatedAt: nowPast(250),
    })
  );

  // 3. SEC-04: Joining guest CANNOT reorder existing roster seats; leaving guest preserves prepReq* fields
  const prepRoom = "PREP12";
  const hostSeatWithPrep = {
    uid: ALICE_UID,
    name: "Alice",
    colorIndex: 0,
    avatarId: 0,
    isBot: false,
    ready: true,
    prepReqNonce: "n1",
    prepReqType: "COLOR",
    prepReqRound: 1,
    prepReqColor: 2,
  };
  const bobSeat = {
    uid: BOB_UID,
    name: "Bob",
    colorIndex: 1,
    avatarId: 1,
    isBot: false,
    ready: true,
  };
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(prepRoom).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode: prepRoom,
        memberUids: [ALICE_UID, BOB_UID],
        activeMemberUids: [ALICE_UID, BOB_UID],
        roster: [hostSeatWithPrep, bobSeat],
        status: "LOBBY",
      })
    );
  });
  const carolSeat = { uid: CAROL_UID, name: "Carol", colorIndex: 2, avatarId: 2, isBot: false, ready: true };
  await assertFails(
    carolDb.collection("onlineRooms").doc(prepRoom).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      roster: [bobSeat, hostSeatWithPrep, carolSeat],
      updatedAt: nowPast(200),
    })
  );
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(prepRoom).update({
      memberUids: [ALICE_UID],
      activeMemberUids: [ALICE_UID],
      emptySince: null,
      roster: [hostSeatWithPrep],
      updatedAt: nowPast(150),
    })
  );
});

test("40. Pass-13 Hardening: SEC-02 mid-match roster pre-inflation blocked, SEC-03 slot bounds/UTC anchor, SEC-04 seat bounds/leave order", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  // 1. SEC-02: Host CANNOT pre-inflate roster from 2 to 6 during IN_PROGRESS before finishing
  const rCode = "PREINF";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(rCode).set(
      makeRoomPayload({
        gameId: "risk_world",
        roomCode: rCode,
        memberUids: [ALICE_UID, BOB_UID],
        activeMemberUids: [ALICE_UID, BOB_UID],
        roster: [
          { uid: ALICE_UID, name: "Alice", colorIndex: 0, avatarId: 0, isBot: false, ready: true },
          { uid: BOB_UID, name: "Bob", colorIndex: 1, avatarId: 1, isBot: false, ready: true },
        ],
        status: "IN_PROGRESS",
        phase: "REINFORCE",
        revision: 3,
      })
    );
  });
  await assertFails(
    aliceDb.collection("onlineRooms").doc(rCode).update({
      revision: 4,
      roster: [
        { uid: ALICE_UID, name: "Alice", colorIndex: 0, avatarId: 0, isBot: false, ready: true },
        { uid: BOB_UID, name: "Bob", colorIndex: 1, avatarId: 1, isBot: false, ready: true },
        { uid: "bot_1", name: "Bot 1", colorIndex: 2, avatarId: 2, isBot: true, ready: true },
        { uid: "bot_2", name: "Bot 2", colorIndex: 3, avatarId: 3, isBot: true, ready: true },
        { uid: "bot_3", name: "Bot 3", colorIndex: 4, avatarId: 4, isBot: true, ready: true },
        { uid: "bot_4", name: "Bot 4", colorIndex: 5, avatarId: 5, isBot: true, ready: true },
      ],
      updatedAt: nowPast(400),
    })
  );

  // 2. SEC-03: Reject oversized coinReward, unknown mission slot key, and stale off-day same-day update
  const carolWallet = carolDb.collection("users").doc(CAROL_UID).collection("dailyMissions").doc("current");
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "gh_play_any_game",
            gameId: "all_games",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 999,
            progress: 0,
            claimed: false,
          },
        ],
      })
    )
  );
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "gh_play_any_game",
            gameId: "all_games",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 75,
            progress: 0,
            claimed: false,
            injected: true,
          },
        ],
      })
    )
  );
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(CAROL_UID).collection("dailyMissions").doc("current").set(
      makeInitialMissionsPayload(CAROL_UID, { dayKey: utcDayKey(-1) })
    );
  });
  await assertFails(
    carolWallet.update({
      rerollCount: 1,
      updatedAt: nowPast(300),
    })
  );

  // 3. SEC-04: Reject invalid seat bounds (name > 40, avatarId > 29, unknown key) and leaving-guest reorder
  const ordRoom = "ORDLVE";
  const seatA = { uid: ALICE_UID, name: "Alice", colorIndex: 0, avatarId: 0, isBot: false, ready: true };
  const seatB = { uid: BOB_UID, name: "Bob", colorIndex: 1, avatarId: 1, isBot: false, ready: true };
  const seatC = { uid: CAROL_UID, name: "Carol", colorIndex: 2, avatarId: 2, isBot: false, ready: true };
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("onlineRooms").doc(ordRoom).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode: ordRoom,
        memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
        activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
        roster: [seatA, seatB, seatC],
        status: "LOBBY",
      })
    );
  });
  // Leaving guest Carol CANNOT reorder Alice & Bob while leaving
  await assertFails(
    carolDb.collection("onlineRooms").doc(ordRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [seatB, seatA],
      updatedAt: nowPast(220),
    })
  );
  // Updating own seat with avatarId=99 or name > 40 fails
  await assertFails(
    bobDb.collection("onlineRooms").doc(ordRoom).update({
      roster: [seatA, { ...seatB, avatarId: 99 }, seatC],
      updatedAt: nowPast(210),
    })
  );
  await assertFails(
    bobDb.collection("onlineRooms").doc(ordRoom).update({
      roster: [seatA, { ...seatB, name: "X".repeat(45) }, seatC],
      updatedAt: nowPast(205),
    })
  );
  // Exact order leave succeeds
  await assertSucceeds(
    carolDb.collection("onlineRooms").doc(ordRoom).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [seatA, seatB],
      updatedAt: nowPast(200),
    })
  );
});

test("41. Pass-14 Hardening (SEC-01, SEC-02, SEC-04): LOBBY non-bot UID membership, DoW/Shelem mission templates & slot reward match, prepReq* bounds, unknown seat keys, and duplicate join", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();

  const roomCode = "P14SEC";
  const hostSeat = { uid: ALICE_UID, name: "Alice", colorIndex: 0, avatarId: 0, isBot: false, ready: true };
  const bobSeat = { uid: BOB_UID, name: "Bob", colorIndex: 1, avatarId: 1, isBot: false, ready: true };

  // 1. SEC-01: Host creates valid LOBBY room
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).set(
      makeRoomPayload({
        gameId: "catan_classic",
        roomCode,
        memberUids: [ALICE_UID],
        activeMemberUids: [ALICE_UID],
        roster: [hostSeat],
        status: "LOBBY",
      })
    )
  );

  // SEC-01: Host CANNOT inject fake non-bot seat whose UID is not in memberUids
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        hostSeat,
        { uid: "fake_human_uid", name: "Ghost", colorIndex: 1, avatarId: 2, isBot: false, ready: true },
      ],
      updatedAt: nowPast(500),
    })
  );

  // SEC-01: Host CANNOT mark a bot seat using an existing human member's UID
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        hostSeat,
        { uid: ALICE_UID, name: "BotSpoof", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(490),
    })
  );

  // Legitimate bot seat (isBot: true, non-member UID) IS allowed in LOBBY
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        hostSeat,
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(480),
    })
  );

  // 2. SEC-04: Reject unknown key on roster seat and out-of-range/oversized prepReq* fields
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, injectedSeatKey: "nope" },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(470),
    })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, prepReqNonce: "N".repeat(65) },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(465),
    })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, prepReqType: "T".repeat(33) },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(460),
    })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, prepReqRound: 101 },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(455),
    })
  );
  await assertFails(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, prepReqColor: 15 },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(450),
    })
  );

  // Valid bounded prepReq* succeeds
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: [
        { ...hostSeat, prepReqNonce: "req-1", prepReqType: "PICK_COLOR", prepReqRound: 1, prepReqColor: 2 },
        { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
      ],
      updatedAt: nowPast(440),
    })
  );

  // 3. SEC-03 / SEC-04: Non-vacuous duplicate-UID join rejection (Carol is NOT in memberUids yet,
  //    but a bot seat already holds CAROL_UID so join reaches onlyAppendsOwnRosterSeat -> !rosterContainsUid)
  const validRoster = [
    { ...hostSeat, prepReqNonce: "req-1", prepReqType: "PICK_COLOR", prepReqRound: 1, prepReqColor: 2 },
    { uid: "bot_1", name: "Bot 1", colorIndex: 1, avatarId: 2, isBot: true, ready: true },
  ];
  await assertSucceeds(
    bobDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      activeMemberUids: [ALICE_UID, BOB_UID],
      emptySince: null,
      roster: [...validRoster, bobSeat],
      updatedAt: nowPast(430),
    })
  );
  // Host adds a bot seat carrying CAROL_UID (allowed since CAROL_UID is not in memberUids)
  const rosterWithCarolBot = [
    ...validRoster,
    bobSeat,
    { uid: CAROL_UID, name: "Carol Bot", colorIndex: 3, avatarId: 4, isBot: true, ready: true },
  ];
  await assertSucceeds(
    aliceDb.collection("onlineRooms").doc(roomCode).update({
      roster: rosterWithCarolBot,
      updatedAt: nowPast(425),
    })
  );
  // Carol (not yet in memberUids) tries to join and append a second CAROL_UID seat -> rejected by !rosterContainsUid
  await assertFails(
    carolDb.collection("onlineRooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      activeMemberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      emptySince: null,
      roster: [
        ...rosterWithCarolBot,
        { uid: CAROL_UID, name: "Carol", colorIndex: 4, avatarId: 5, isBot: false, ready: false },
      ],
      updatedAt: nowPast(420),
    })
  );

  // 4. SEC-01 / SEC-02: Canonical mission metadata binding (target reduction, gameId/objectiveType/coinReward mismatch rejected;
  //    ct_spend_50k_trades target=50000 and registered DoW template accepted and claimed atomically)
  const carolWallet = carolDb.collection("users").doc(CAROL_UID).collection("dailyMissions").doc("current");
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "forged_custom_mission",
            gameId: "all_games",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 100,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "dow_play_1_match",
            gameId: "forged_game_id",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 115,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  // Target-reduction attack: mars_play_5_projects canonical target is 5, NOT 1
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "mars_play_5_projects",
            gameId: "terraforming_mars",
            objectiveType: "MARS_PLAY_PROJECTS",
            target: 1,
            coinReward: 65,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  // Mismatched objectiveType or coinReward for dow_play_1_match rejected
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "dow_play_1_match",
            gameId: "dead_of_winter",
            objectiveType: "WIN_MATCH",
            target: 1,
            coinReward: 115,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  await assertFails(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        missions: [
          {
            templateId: "dow_play_1_match",
            gameId: "dead_of_winter",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 175,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  await assertSucceeds(
    carolWallet.set(
      makeInitialMissionsPayload(CAROL_UID, {
        guildCoins: 0,
        totalMissionsCompleted: 0,
        missions: [
          {
            templateId: "dow_play_1_match",
            gameId: "dead_of_winter",
            objectiveType: "PLAY_MATCH",
            target: 1,
            coinReward: 115,
            progress: 1,
            claimed: false,
          },
          {
            templateId: "ct_spend_50k_trades",
            gameId: "chinatown_1965",
            objectiveType: "SPEND_TRADE_CASH",
            target: 50000,
            coinReward: 100,
            progress: 25000,
            claimed: false,
          },
        ],
      })
    )
  );
  // Inflated claim above authoritative dow_play_1_match reward (115) fails
  const today = utcDayKey(0);
  const slot0ReceiptId = `${today}_slot0`;
  const badBatch = carolDb.batch();
  badBatch.set(
    carolDb.collection("users").doc(CAROL_UID).collection("missionRewards").doc(slot0ReceiptId),
    {
      userId: CAROL_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "dow_play_1_match",
      gameId: "dead_of_winter",
      missionTitle: "Winter Watch",
      coinsAwarded: 150,
      createdAt: nowPast(350),
    }
  );
  badBatch.update(carolWallet, {
    guildCoins: 150,
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: slot0ReceiptId,
    missions: [
      {
        templateId: "dow_play_1_match",
        gameId: "dead_of_winter",
        objectiveType: "PLAY_MATCH",
        target: 1,
        coinReward: 115,
        progress: 1,
        claimed: true,
      },
      {
        templateId: "ct_spend_50k_trades",
        gameId: "chinatown_1965",
        objectiveType: "SPEND_TRADE_CASH",
        target: 50000,
        coinReward: 100,
        progress: 25000,
        claimed: false,
      },
    ],
    updatedAt: nowPast(350),
  });
  await assertFails(badBatch.commit());

  // Exact authoritative DoW reward (115) succeeds atomically
  const okBatch = carolDb.batch();
  okBatch.set(
    carolDb.collection("users").doc(CAROL_UID).collection("missionRewards").doc(slot0ReceiptId),
    {
      userId: CAROL_UID,
      dayKey: today,
      rewardType: "MISSION_CLAIM",
      slotIndex: 0,
      templateId: "dow_play_1_match",
      gameId: "dead_of_winter",
      missionTitle: "Winter Watch",
      coinsAwarded: 115,
      createdAt: nowPast(300),
    }
  );
  okBatch.update(carolWallet, {
    guildCoins: 115,
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: slot0ReceiptId,
    missions: [
      {
        templateId: "dow_play_1_match",
        gameId: "dead_of_winter",
        objectiveType: "PLAY_MATCH",
        target: 1,
        coinReward: 115,
        progress: 1,
        claimed: true,
      },
      {
        templateId: "ct_spend_50k_trades",
        gameId: "chinatown_1965",
        objectiveType: "SPEND_TRADE_CASH",
        target: 50000,
        coinReward: 100,
        progress: 25000,
        claimed: false,
      },
    ],
    updatedAt: nowPast(300),
  });
  await assertSucceeds(okBatch.commit());
});

test("Pass 16 SEC-01: all 35 canonical DailyMissionCatalog templates are accepted by Firestore rules and tampered metadata is rejected", async () => {
  const ALL_35_TEMPLATES = [
    { templateId: "gh_play_any_game", gameId: "all_games", objectiveType: "PLAY_MATCH", target: 1, coinReward: 75 },
    { templateId: "gh_play_2_any_games", gameId: "all_games", objectiveType: "PLAY_MATCH", target: 2, coinReward: 120 },
    { templateId: "gh_win_any_game", gameId: "all_games", objectiveType: "WIN_MATCH", target: 1, coinReward: 175 },
    { templateId: "ct_claim_5_lots", gameId: "chinatown_1965", objectiveType: "CLAIM_PLOTS", target: 5, coinReward: 60 },
    { templateId: "ct_build_4_shops", gameId: "chinatown_1965", objectiveType: "BUILD_SHOPS", target: 4, coinReward: 70 },
    { templateId: "ct_collect_2_income", gameId: "chinatown_1965", objectiveType: "COLLECT_INCOME_ROUNDS", target: 2, coinReward: 65 },
    { templateId: "ct_tutorial_refresh", gameId: "chinatown_1965", objectiveType: "COMPLETE_TUTORIAL", target: 1, coinReward: 50 },
    { templateId: "ct_close_2_trades", gameId: "chinatown_1965", objectiveType: "CLOSE_TRADES", target: 2, coinReward: 95 },
    { templateId: "ct_spend_50k_trades", gameId: "chinatown_1965", objectiveType: "SPEND_TRADE_CASH", target: 50000, coinReward: 100 },
    { templateId: "ct_build_7_shops", gameId: "chinatown_1965", objectiveType: "BUILD_SHOPS", target: 7, coinReward: 110 },
    { templateId: "ct_play_1_match", gameId: "chinatown_1965", objectiveType: "PLAY_MATCH", target: 1, coinReward: 115 },
    { templateId: "ct_win_1_match", gameId: "chinatown_1965", objectiveType: "WIN_MATCH", target: 1, coinReward: 160 },
    { templateId: "ct_complete_1_monopoly", gameId: "chinatown_1965", objectiveType: "COMPLETE_MONOPOLY", target: 1, coinReward: 140 },
    { templateId: "ct_close_4_trades", gameId: "chinatown_1965", objectiveType: "CLOSE_TRADES", target: 4, coinReward: 150 },
    { templateId: "risk_conquer_5_territories", gameId: "risk_world", objectiveType: "CONQUER_TERRITORIES", target: 5, coinReward: 65 },
    { templateId: "risk_win_3_battles", gameId: "risk_world", objectiveType: "WIN_BATTLES", target: 3, coinReward: 60 },
    { templateId: "risk_trade_1_card_set", gameId: "risk_world", objectiveType: "TRADE_WAR_CARDS", target: 1, coinReward: 95 },
    { templateId: "risk_claim_1_continent", gameId: "risk_world", objectiveType: "CLAIM_CONTINENT", target: 1, coinReward: 115 },
    { templateId: "risk_conquer_12_territories", gameId: "risk_world", objectiveType: "CONQUER_TERRITORIES", target: 12, coinReward: 145 },
    { templateId: "risk_win_1_match", gameId: "risk_world", objectiveType: "WIN_MATCH", target: 1, coinReward: 170 },
    { templateId: "mars_play_5_projects", gameId: "terraforming_mars", objectiveType: "MARS_PLAY_PROJECTS", target: 5, coinReward: 65 },
    { templateId: "mars_raise_terraform_5", gameId: "terraforming_mars", objectiveType: "MARS_RAISE_TERRAFORM", target: 5, coinReward: 70 },
    { templateId: "mars_claim_1_milestone", gameId: "terraforming_mars", objectiveType: "MARS_CLAIM_MILESTONE", target: 1, coinReward: 105 },
    { templateId: "mars_play_1_match", gameId: "terraforming_mars", objectiveType: "PLAY_MATCH", target: 1, coinReward: 115 },
    { templateId: "mars_win_1_match", gameId: "terraforming_mars", objectiveType: "WIN_MATCH", target: 1, coinReward: 175 },
    { templateId: "dow_eliminate_4_zombies", gameId: "dead_of_winter", objectiveType: "DOW_ELIMINATE_ZOMBIES", target: 4, coinReward: 65 },
    { templateId: "dow_scavenge_4_supplies", gameId: "dead_of_winter", objectiveType: "DOW_SCAVENGE_SUPPLIES", target: 4, coinReward: 60 },
    { templateId: "dow_contribute_3_crisis", gameId: "dead_of_winter", objectiveType: "DOW_CONTRIBUTE_CRISIS", target: 3, coinReward: 100 },
    { templateId: "dow_play_1_match", gameId: "dead_of_winter", objectiveType: "PLAY_MATCH", target: 1, coinReward: 115 },
    { templateId: "dow_win_1_match", gameId: "dead_of_winter", objectiveType: "WIN_MATCH", target: 1, coinReward: 175 },
    { templateId: "shelem_win_6_tricks", gameId: "shelem_classic", objectiveType: "SHELEM_WIN_TRICKS", target: 6, coinReward: 60 },
    { templateId: "shelem_play_1_match", gameId: "shelem_classic", objectiveType: "PLAY_MATCH", target: 1, coinReward: 70 },
    { templateId: "shelem_fulfill_2_contracts", gameId: "shelem_classic", objectiveType: "SHELEM_FULFILL_CONTRACT", target: 2, coinReward: 105 },
    { templateId: "shelem_fulfill_4_contracts", gameId: "shelem_classic", objectiveType: "SHELEM_FULFILL_CONTRACT", target: 4, coinReward: 155 },
    { templateId: "shelem_win_1_match", gameId: "shelem_classic", objectiveType: "WIN_MATCH", target: 1, coinReward: 170 },
  ];

  // Validate all 35 templates in 7 batches of 5 slots each
  for (let batchIdx = 0; batchIdx < ALL_35_TEMPLATES.length; batchIdx += 5) {
    const uid = `u_tpl_batch_${batchIdx / 5}`;
    const db = testEnv.authenticatedContext(uid).firestore();
    const walletRef = db.collection("users").doc(uid).collection("dailyMissions").doc("current");
    const missions = ALL_35_TEMPLATES.slice(batchIdx, batchIdx + 5).map((t) => ({
      ...t,
      progress: 0,
      claimed: false,
    }));
    await assertSucceeds(
      walletRef.set(makeInitialMissionsPayload(uid, { guildCoins: 0, totalMissionsCompleted: 0, missions }))
    );
  }

  // Tampered target or coinReward on canonical templates must be rejected
  const badUid = "u_tpl_tampered";
  const badWallet = testEnv.authenticatedContext(badUid).firestore().collection("users").doc(badUid).collection("dailyMissions").doc("current");
  await assertFails(
    badWallet.set(
      makeInitialMissionsPayload(badUid, {
        missions: [
          {
            templateId: "risk_conquer_12_territories",
            gameId: "risk_world",
            objectiveType: "CONQUER_TERRITORIES",
            target: 1, // canonical is 12
            coinReward: 145,
            progress: 1,
            claimed: false,
          },
        ],
      })
    )
  );
  await assertFails(
    badWallet.set(
      makeInitialMissionsPayload(badUid, {
        missions: [
          {
            templateId: "shelem_fulfill_4_contracts",
            gameId: "shelem_classic",
            objectiveType: "SHELEM_FULFILL_CONTRACT",
            target: 4,
            coinReward: 160, // canonical is 155
            progress: 0,
            claimed: false,
          },
        ],
      })
    )
  );
});


