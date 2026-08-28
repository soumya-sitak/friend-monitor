require("dotenv").config();
const http = require("http");
const express = require("express");
const cors = require("cors");
const { WebSocketServer } = require("ws");
const { ensureBucket } = require("./db/minio");
const { setupWebSocket } = require("./websocket/hub");

const authRoutes = require("./routes/auth");
const pairsRoutes = require("./routes/pairs");
const telemetryRoutes = require("./routes/telemetry");
const notificationsRoutes = require("./routes/notifications");
const mediaRoutes = require("./routes/media");

const app = express();
const PORT = process.env.PORT || 3000;

app.use(cors());
app.use(express.json({ limit: "1mb" }));

app.get("/", (_req, res) => {
  res.json({ service: "friend-monitor-api", status: "running" });
});

app.use("/auth", authRoutes);
app.use("/pairs", pairsRoutes);
app.use("/telemetry", telemetryRoutes);
app.use("/notifications", notificationsRoutes);
app.use("/media", mediaRoutes);

const server = http.createServer(app);
const wss = new WebSocketServer({ server, path: "/live" });
setupWebSocket(wss);

async function start() {
  try {
    await ensureBucket();
  } catch (err) {
    console.warn("MinIO bucket setup warning:", err.message);
  }

  server.listen(PORT, () => {
    console.log(`Friend Monitor API running on port ${PORT}`);
  });
}

start();
