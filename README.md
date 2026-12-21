# Friend Monitor

A privacy-first, mutual-consent Android app for sharing live location, battery status, notifications, and media with one paired friend. Data is stored on your own self-hosted server—not Firebase or third-party clouds.

## Live Demo (Browser Only)

An interactive static demo is included in [`demo/`](demo/index.html) so you can showcase the **Friend 1 (Alice)** and **Friend 2 (Bob)** experience without running a backend:

- Switch between Friend 1 and Friend 2 perspectives
- Simulate location updates, battery drain, and shared notifications
- Toggle between decrypted text and simulated AES-GCM payloads
- **Zero backend required:** all demo state is stored temporarily in your browser's `localStorage` (with a **Reset Demo** button)

To host the demo on **Cloudflare Pages**, connect this repo and set:
- **Build command:** *(leave empty)*
- **Output directory:** `demo`

## Architecture

- **Android**: Kotlin, Jetpack Compose, Retrofit, Room-ready data layer, OSMDroid maps
- **Backend**: Node.js, Express, WebSocket (`/live`), PostgreSQL, MinIO
- **Security**: JWT auth, mutual pairing with accept step, AES-GCM E2E encryption for notifications

## Quick Start (Self-Host Backend)

### Option A: Docker Compose (recommended)

```bash
git clone https://github.com/soumya-sitak/friend-monitor.git
cd friend-monitor/backend
cp .env.example .env
# Edit .env and set strong values for POSTGRES_PASSWORD, JWT_SECRET, MINIO_ACCESS_KEY, MINIO_SECRET_KEY
docker compose up -d --build
```

The hardened `docker-compose.yml` keeps PostgreSQL and MinIO internal to the Docker network and binds the API to `127.0.0.1:3000` so you can expose it safely via **Cloudflare Tunnel** (`cloudflared`) or **Caddy**.

### Option B: Local Node

```bash
cd backend
cp .env.example .env
# Start Postgres and MinIO separately, or use docker compose for just those services
npm install
npm run migrate
npm start
```

### Test the API

```bash
# Register user A
curl -s -X POST http://localhost:3000/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"a@test.com","password":"test1234","displayName":"Alice","phoneNumber":"+15551234567"}'

# Register user B
curl -s -X POST http://localhost:3000/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"b@test.com","password":"test1234","displayName":"Bob","phoneNumber":"+15559876543"}'
```

## Android Setup

1. Install **Android Studio** on Windows (recommended for WSL2 users).
2. Open `android/` from the Windows path: `\\wsl$\Ubuntu\home\soumya\workspace\friend-monitor\android`
3. Default API URL is `http://10.0.2.2:3000` (emulator → host). For a physical device, change `API_BASE_URL` in `app/build.gradle.kts`:

```kotlin
buildConfigField("String", "API_BASE_URL", "\"http://192.168.x.x:3000\"")
```

4. Build and run on two physical phones for location/notification testing.

### Required Android permissions (granted in-app)

| Permission | Purpose |
|------------|---------|
| Location (foreground + background) | Live location sharing |
| Notification listener | Read notifications to share with friend |
| Record audio / Camera | Manual voice and photo capture |
| Post notifications | Foreground location service notification |

## User Flow

1. Both users register and accept the privacy consent screen.
2. User A creates a 6-digit invite code.
3. User B joins with the code.
4. User A accepts pairing → E2E encryption key is established.
5. Dashboard shows friend's map, battery, notifications, and media.

## TLS Deployment (Production)

For complete privacy on the wire, deploy behind HTTPS:

### 1. VPS with Docker

```bash
# On your VPS
git clone <your-repo> friend-monitor
cd friend-monitor/backend
docker compose up -d
```

### 2. Reverse proxy with Caddy (auto TLS)

```caddy
friendmonitor.yourdomain.com {
    reverse_proxy localhost:3000
}
```

Caddy obtains a Let's Encrypt certificate automatically.

### 3. Update Android `API_BASE_URL`

```kotlin
buildConfigField("String", "API_BASE_URL", "\"https://friendmonitor.yourdomain.com\"")
```

Remove `android:usesCleartextTraffic="true"` from `AndroidManifest.xml` for production builds.

### 4. Secrets

Change these in production:
- `JWT_SECRET` — long random string
- Postgres password
- MinIO credentials

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| POST | `/auth/register` | Create account |
| POST | `/auth/login` | Login |
| POST | `/pairs/invite` | Create invite code |
| POST | `/pairs/join` | Join with code |
| POST | `/pairs/accept` | Accept pairing |
| GET | `/pairs/status` | Pair status |
| POST | `/pairs/unpair` | Unpair and delete shared data |
| POST | `/telemetry/location` | Upload location + battery |
| GET | `/telemetry/friend` | Friend's latest telemetry |
| POST | `/notifications` | Upload encrypted notification |
| GET | `/notifications` | Friend's notifications |
| POST | `/media` | Upload image/audio |
| GET | `/media` | List friend's media |
| WS | `/live?token=JWT` | Real-time push |

## Privacy

- Pairing requires **both users to accept**.
- Notifications are **encrypted client-side** before upload.
- **Unpair** deletes all telemetry, notifications, and media for the pair from the server.
- No analytics SDKs included.
- Location sharing uses a **visible foreground service** notification.

## Project Structure

```
friend-monitor/
├── android/          # Kotlin Compose app
├── backend/          # Node.js API + Docker Compose
└── README.md
```
