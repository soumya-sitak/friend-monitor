const jwt = require("jsonwebtoken");
const pool = require("../db/pool");
const { getFriendId } = require("../db/helpers");

function setupWebSocket(wss) {
  const clients = new Map();

  global.broadcastTelemetry = (senderId, telemetry) => {
    broadcastToFriend(senderId, { type: "telemetry", data: telemetry });
  };

  global.broadcastNotification = (senderId, notification) => {
    broadcastToFriend(senderId, { type: "notification", data: notification });
  };

  global.broadcastMedia = (senderId, media) => {
    broadcastToFriend(senderId, { type: "media", data: media });
  };

  async function broadcastToFriend(senderId, message) {
    const friendId = await getFriendId(senderId);
    if (!friendId) return;

    const ws = clients.get(friendId);
    if (ws && ws.readyState === 1) {
      ws.send(JSON.stringify(message));
    }
  }

  wss.on("connection", async (ws, req) => {
    const url = new URL(req.url, "http://localhost");
    const token = url.searchParams.get("token");
    if (!token) {
      ws.close(4001, "Missing token");
      return;
    }

    let userId;
    try {
      const payload = jwt.verify(token, process.env.JWT_SECRET);
      userId = payload.id;
    } catch {
      ws.close(4001, "Invalid token");
      return;
    }

    clients.set(userId, ws);
    ws.send(JSON.stringify({ type: "connected", userId }));

    ws.on("close", () => {
      clients.delete(userId);
    });

    ws.on("message", async (raw) => {
      try {
        const msg = JSON.parse(raw.toString());
        if (msg.type === "ping") {
          ws.send(JSON.stringify({ type: "pong" }));
        }
      } catch {
        // ignore malformed messages
      }
    });
  });
}

module.exports = { setupWebSocket };
