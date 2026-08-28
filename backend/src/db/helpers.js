const pool = require("../db/pool");

async function getActivePair(userId) {
  const result = await pool.query(
    `SELECT * FROM pairs
     WHERE status = 'active'
       AND (user_a_id = $1 OR user_b_id = $1)
     ORDER BY accepted_at DESC
     LIMIT 1`,
    [userId]
  );
  return result.rows[0] || null;
}

async function getFriendId(userId) {
  const pair = await getActivePair(userId);
  if (!pair) return null;
  return pair.user_a_id === userId ? pair.user_b_id : pair.user_a_id;
}

async function getFriendProfile(userId) {
  const friendId = await getFriendId(userId);
  if (!friendId) return null;

  const result = await pool.query(
    `SELECT id, display_name, phone_number, email FROM users WHERE id = $1`,
    [friendId]
  );
  return result.rows[0] || null;
}

module.exports = { getActivePair, getFriendId, getFriendProfile };
