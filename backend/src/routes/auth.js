const express = require("express");
const bcrypt = require("bcryptjs");
const jwt = require("jsonwebtoken");
const pool = require("../db/pool");
const { authMiddleware } = require("../middleware/auth");

const router = express.Router();

function signToken(user) {
  return jwt.sign({ id: user.id, email: user.email }, process.env.JWT_SECRET, {
    expiresIn: "30d",
  });
}

router.post("/register", async (req, res) => {
  const { email, password, displayName, phoneNumber } = req.body;
  if (!email || !password || !displayName) {
    return res.status(400).json({ error: "email, password, and displayName are required" });
  }

  const existing = await pool.query("SELECT id FROM users WHERE email = $1", [email]);
  if (existing.rows.length > 0) {
    return res.status(409).json({ error: "Email already registered" });
  }

  const passwordHash = await bcrypt.hash(password, 12);
  const result = await pool.query(
    `INSERT INTO users (email, password_hash, display_name, phone_number)
     VALUES ($1, $2, $3, $4)
     RETURNING id, email, display_name, phone_number`,
    [email, passwordHash, displayName, phoneNumber || null]
  );

  const user = result.rows[0];
  res.status(201).json({ token: signToken(user), user });
});

router.post("/login", async (req, res) => {
  const { email, password } = req.body;
  if (!email || !password) {
    return res.status(400).json({ error: "email and password are required" });
  }

  const result = await pool.query(
    "SELECT id, email, password_hash, display_name, phone_number FROM users WHERE email = $1",
    [email]
  );
  const user = result.rows[0];
  if (!user || !(await bcrypt.compare(password, user.password_hash))) {
    return res.status(401).json({ error: "Invalid credentials" });
  }

  res.json({
    token: signToken(user),
    user: {
      id: user.id,
      email: user.email,
      display_name: user.display_name,
      phone_number: user.phone_number,
    },
  });
});

router.get("/me", authMiddleware, async (req, res) => {
  const result = await pool.query(
    "SELECT id, email, display_name, phone_number FROM users WHERE id = $1",
    [req.user.id]
  );
  if (result.rows.length === 0) {
    return res.status(404).json({ error: "User not found" });
  }
  res.json({ user: result.rows[0] });
});

module.exports = router;
