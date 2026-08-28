const express = require("express");
const { v4: uuidv4 } = require("uuid");
const pool = require("../db/pool");
const { authMiddleware } = require("../middleware/auth");
const { getActivePair, getFriendProfile } = require("../db/helpers");

const router = express.Router();

function generateInviteCode() {
  return Math.floor(100000 + Math.random() * 900000).toString();
}

router.post("/invite", authMiddleware, async (req, res) => {
  const existing = await getActivePair(req.user.id);
  if (existing) {
    return res.status(400).json({ error: "You already have an active pair. Unpair first." });
  }

  const pending = await pool.query(
    `SELECT id FROM pairs WHERE user_a_id = $1 AND status = 'pending' AND user_b_id IS NULL`,
    [req.user.id]
  );
  if (pending.rows.length > 0) {
    const codeResult = await pool.query(
      "SELECT invite_code FROM pairs WHERE id = $1",
      [pending.rows[0].id]
    );
    return res.json({ inviteCode: codeResult.rows[0].invite_code, pairId: pending.rows[0].id });
  }

  const inviteCode = generateInviteCode();
  const result = await pool.query(
    `INSERT INTO pairs (user_a_id, invite_code, status)
     VALUES ($1, $2, 'pending')
     RETURNING id, invite_code`,
    [req.user.id, inviteCode]
  );

  res.status(201).json({
    inviteCode: result.rows[0].invite_code,
    pairId: result.rows[0].id,
  });
});

router.post("/join", authMiddleware, async (req, res) => {
  const { inviteCode } = req.body;
  if (!inviteCode) {
    return res.status(400).json({ error: "inviteCode is required" });
  }

  const existing = await getActivePair(req.user.id);
  if (existing) {
    return res.status(400).json({ error: "You already have an active pair" });
  }

  const pairResult = await pool.query(
    `SELECT * FROM pairs WHERE invite_code = $1 AND status = 'pending' AND user_b_id IS NULL`,
    [inviteCode]
  );
  const pair = pairResult.rows[0];
  if (!pair) {
    return res.status(404).json({ error: "Invalid or expired invite code" });
  }
  if (pair.user_a_id === req.user.id) {
    return res.status(400).json({ error: "Cannot join your own invite" });
  }

  await pool.query(
    `UPDATE pairs SET user_b_id = $1 WHERE id = $2`,
    [req.user.id, pair.id]
  );

  const inviter = await pool.query(
    "SELECT display_name FROM users WHERE id = $1",
    [pair.user_a_id]
  );

  res.json({
    pairId: pair.id,
    status: "pending_accept",
    inviterName: inviter.rows[0]?.display_name,
    message: "Waiting for friend to accept pairing",
  });
});

router.post("/accept", authMiddleware, async (req, res) => {
  const { pairId, encryptionKey } = req.body;
  if (!pairId) {
    return res.status(400).json({ error: "pairId is required" });
  }

  const pairResult = await pool.query("SELECT * FROM pairs WHERE id = $1", [pairId]);
  const pair = pairResult.rows[0];
  if (!pair || pair.user_a_id !== req.user.id) {
    return res.status(403).json({ error: "Only the invite creator can accept" });
  }
  if (!pair.user_b_id) {
    return res.status(400).json({ error: "No one has joined this invite yet" });
  }
  if (pair.status !== "pending") {
    return res.status(400).json({ error: "Pair is not pending acceptance" });
  }

  const key = encryptionKey || uuidv4();
  await pool.query(
    `UPDATE pairs SET status = 'active', encryption_key = $1, accepted_at = NOW() WHERE id = $2`,
    [key, pairId]
  );

  const friend = await pool.query(
    "SELECT id, display_name, phone_number FROM users WHERE id = $1",
    [pair.user_b_id]
  );

  res.json({
    status: "active",
    encryptionKey: key,
    friend: friend.rows[0],
  });
});

router.get("/status", authMiddleware, async (req, res) => {
  const pair = await getActivePair(req.user.id);
  if (!pair) {
    const pending = await pool.query(
      `SELECT * FROM pairs
       WHERE (user_a_id = $1 OR user_b_id = $1) AND status = 'pending'
       ORDER BY created_at DESC LIMIT 1`,
      [req.user.id]
    );
    if (pending.rows.length === 0) {
      return res.json({ status: "none" });
    }
    const p = pending.rows[0];
    const isInviter = p.user_a_id === req.user.id;
    return res.json({
      status: isInviter ? "pending_accept" : "pending_waiting",
      pairId: p.id,
      inviteCode: isInviter ? p.invite_code : undefined,
    });
  }

  const friend = await getFriendProfile(req.user.id);
  res.json({
    status: "active",
    pairId: pair.id,
    encryptionKey: pair.encryption_key,
    friend,
  });
});

router.post("/unpair", authMiddleware, async (req, res) => {
  const pair = await getActivePair(req.user.id);
  if (!pair) {
    return res.status(400).json({ error: "No active pair" });
  }

  const userIds = [pair.user_a_id, pair.user_b_id];
  await pool.query("DELETE FROM telemetry WHERE user_id = ANY($1)", [userIds]);
  await pool.query("DELETE FROM notifications WHERE user_id = ANY($1)", [userIds]);
  await pool.query("DELETE FROM media WHERE user_id = ANY($1)", [userIds]);
  await pool.query("DELETE FROM pairs WHERE id = $1", [pair.id]);

  res.json({ message: "Unpaired and all shared data deleted" });
});

module.exports = router;
