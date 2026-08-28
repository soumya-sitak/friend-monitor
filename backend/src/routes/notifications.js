const express = require("express");
const pool = require("../db/pool");
const { authMiddleware } = require("../middleware/auth");
const { getFriendId } = require("../db/helpers");

const router = express.Router();

router.post("/", authMiddleware, async (req, res) => {
  const { encryptedPayload } = req.body;
  if (!encryptedPayload) {
    return res.status(400).json({ error: "encryptedPayload is required" });
  }

  const result = await pool.query(
    `INSERT INTO notifications (user_id, encrypted_payload)
     VALUES ($1, $2)
     RETURNING id, encrypted_payload, created_at`,
    [req.user.id, encryptedPayload]
  );

  if (global.broadcastNotification) {
    global.broadcastNotification(req.user.id, result.rows[0]);
  }

  res.status(201).json({ notification: result.rows[0] });
});

router.get("/", authMiddleware, async (req, res) => {
  const friendId = await getFriendId(req.user.id);
  if (!friendId) {
    return res.status(404).json({ error: "No paired friend" });
  }

  const limit = Math.min(parseInt(req.query.limit || "50", 10), 200);
  const result = await pool.query(
    `SELECT id, encrypted_payload, created_at
     FROM notifications WHERE user_id = $1
     ORDER BY created_at DESC LIMIT $2`,
    [friendId, limit]
  );

  res.json({ notifications: result.rows });
});

module.exports = router;
