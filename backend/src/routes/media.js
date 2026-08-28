const express = require("express");
const multer = require("multer");
const pool = require("../db/pool");
const { authMiddleware } = require("../middleware/auth");
const { getFriendId } = require("../db/helpers");
const { uploadMedia, getMediaBuffer } = require("../db/minio");

const router = express.Router();
const upload = multer({ storage: multer.memoryStorage(), limits: { fileSize: 20 * 1024 * 1024 } });

router.post("/", authMiddleware, upload.single("file"), async (req, res) => {
  const mediaType = req.body.mediaType;
  if (!mediaType || !["image", "audio"].includes(mediaType)) {
    return res.status(400).json({ error: "mediaType must be image or audio" });
  }
  if (!req.file) {
    return res.status(400).json({ error: "file is required" });
  }

  const storageKey = await uploadMedia(req.file.buffer, mediaType, req.user.id);
  const result = await pool.query(
    `INSERT INTO media (user_id, media_type, storage_key, encrypted_metadata)
     VALUES ($1, $2, $3, $4)
     RETURNING id, media_type, storage_key, encrypted_metadata, created_at`,
    [req.user.id, mediaType, storageKey, req.body.encryptedMetadata || null]
  );

  if (global.broadcastMedia) {
    global.broadcastMedia(req.user.id, result.rows[0]);
  }

  res.status(201).json({ media: result.rows[0] });
});

router.get("/", authMiddleware, async (req, res) => {
  const friendId = await getFriendId(req.user.id);
  if (!friendId) {
    return res.status(404).json({ error: "No paired friend" });
  }

  const limit = Math.min(parseInt(req.query.limit || "50", 10), 200);
  const result = await pool.query(
    `SELECT id, media_type, storage_key, encrypted_metadata, created_at
     FROM media WHERE user_id = $1
     ORDER BY created_at DESC LIMIT $2`,
    [friendId, limit]
  );

  res.json({ media: result.rows });
});

router.get("/:id", authMiddleware, async (req, res) => {
  const friendId = await getFriendId(req.user.id);
  if (!friendId) {
    return res.status(404).json({ error: "No paired friend" });
  }

  const result = await pool.query(
    `SELECT id, media_type, storage_key, encrypted_metadata, created_at, user_id
     FROM media WHERE id = $1`,
    [req.params.id]
  );
  const media = result.rows[0];
  if (!media || media.user_id !== friendId) {
    return res.status(404).json({ error: "Media not found" });
  }

  const buffer = await getMediaBuffer(media.storage_key);
  const contentType = media.media_type === "image" ? "image/jpeg" : "audio/m4a";
  res.set("Content-Type", contentType);
  res.send(buffer);
});

module.exports = router;
