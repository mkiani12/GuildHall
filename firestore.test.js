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

  // Bob leaves temporarily -> Alice still active, emptySince stays null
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

test("Global Leaderboard: owner bounded increment succeeds, cheating deltas & inconsistent sums fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const initialEntry = {
    uid: ALICE_UID,
    displayName: "Alice",
    avatarId: 5,
    totalOnlineWins: 1,
    totalOnlineMatches: 1,
    ratingPoints: 100,
    riskWins: 1,
    riskMatches: 1,
    riskPoints: 100,
    chinatownWins: 0,
    chinatownMatches: 0,
    chinatownPoints: 0,
    updatedAt: nowPast(2000),
  };

  // Valid create (1 match, 1 win, 100 pts)
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(initialEntry));

  // Valid bounded increment (+1 Chinatown match, +1 win, +100 pts)
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalOnlineWins: 2,
      totalOnlineMatches: 2,
      ratingPoints: 200,
      chinatownWins: 1,
      chinatownMatches: 1,
      chinatownPoints: 100,
      updatedAt: nowPast(1000),
    })
  );

  // Cheating jump (+500 pts) REJECTED
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      ratingPoints: 700,
      riskPoints: 600,
      updatedAt: nowPast(500),
    })
  );

  // Inconsistent sum (totalOnlineWins != riskWins + chinatownWins) REJECTED
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      totalOnlineWins: 3,
      totalOnlineMatches: 3,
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

  // Valid atomic mission claim (gh_play_any_game = 75 coins) with deterministic receipt ID
  const missionReceiptId = `${today}_gh_play_any_game`;
  const missionReceiptRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("missionRewards")
    .doc(missionReceiptId);

  const batchMission = aliceDb.batch();
  batchMission.set(missionReceiptRef, {
    userId: ALICE_UID,
    dayKey: today,
    rewardType: "MISSION_CLAIM",
    templateId: "gh_play_any_game",
    gameId: "all_games",
    missionTitle: "GuildHall Warm-Up",
    coinsAwarded: 75,
    createdAt: nowPast(400),
  });
  batchMission.update(walletRef, {
    guildCoins: 100, // 25 + 75
    totalMissionsCompleted: 1,
    streakDays: 1,
    lastCompletedDayKey: today,
    lastRewardId: missionReceiptId,
    updatedAt: nowPast(400),
  });
  await assertSucceeds(batchMission.commit());

  // Reusing same mission receipt or inflating reward for gh_play_any_game (999 instead of 75) REJECTED!
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("missionRewards")
      .doc(`${today}_ct_build_4_shops`)
      .set({
        userId: ALICE_UID,
        dayKey: today,
        rewardType: "MISSION_CLAIM",
        templateId: "ct_build_4_shops",
        gameId: "chinatown_1965",
        missionTitle: "Hacked Reward",
        coinsAwarded: 500, // actual is 70!
        createdAt: nowPast(300),
      })
  );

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
    guildCoins: 70, // 100 - 30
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
