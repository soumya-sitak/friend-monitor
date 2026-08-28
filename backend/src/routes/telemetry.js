const express = require("express");
const pool = require("../db/pool");
const { authMiddleware } = require("../middleware/auth");
const { getFriendId } = require("../db/helpers");

const router = express.Router();

router.post("/location", authMiddleware, async (req, res) => {
  const { latitude, longitude, batteryLevel, isCharging } = req.body;
  if (latitude == null || longitude == null) {
    return res.status(400).json({ error: "latitude and longitude are required" });
  }

  const result = await pool.query(
    `INSERT INTO telemetry (user_id, latitude, longitude, battery_level, is_charging)
     VALUES ($1, $2, $3, $4, $5)
     RETURNING id, latitude, longitude, battery_level, is_charging, recorded_at`,
    [req.user.id, latitude, longitude, batteryLevel ?? null, isCharging ?? false]
  );

  const telemetry = result.rows[0];

  if (global.broadcastTelemetry) {
    global.broadcastTelemetry(req.user.id, telemetry);
  }

  res.status(201).json({ telemetry });
});

router.get("/friend", authMiddleware, async (req, res) => {
  const friendId = await getFriendId(req.user.id);
  if (!friendId) {
    return res.status(404).json({ error: "No paired friend" });
  }

  const result = await pool.query(
    `SELECT latitude, longitude, battery_level, is_charging, recorded_at
     FROM telemetry WHERE user_id = $1
     ORDER BY recorded_at DESC LIMIT 1`,
    [friendId]
  );

  if (result.rows.length === 0) {
    return res.json({ telemetry: null });
  }

  res.json({ telemetry: result.rows[0] });
});

router.get("/history", authMiddleware, async (req, res) => {
  const friendId = await getFriendId(req.user.id);
  if (!friendId) {
    return res.status(404).json({ error: "No paired friend" });
  }

  const limit = Math.min(parseInt(req.query.limit || "50", 10), 200);
  const result = await pool.query(
    `SELECT latitude, longitude, battery_level, is_charging, recorded_at
     FROM telemetry WHERE user_id = $1
     ORDER BY recorded_at DESC LIMIT $2`,
    [friendId, limit]
  );

  res.json({ history: result.rows });
});

module.exports = router;
