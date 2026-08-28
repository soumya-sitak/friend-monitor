# Friend Monitor

A privacy-first, mutual-consent Android app for sharing live location, battery status, notifications, and media with one paired friend. Data is stored on your own self-hosted server—not Firebase or third-party clouds.

## Architecture

- **Android**: Kotlin, Jetpack Compose, Retrofit, Room-ready data layer, OSMDroid maps
- **Backend**: Node.js, Express, WebSocket (`/live`), PostgreSQL, MinIO
- **Security**: JWT auth, mutual pairing with accept step, AES-GCM E2E encryption for notifications

## Quick Start (Backend)

### Option A: Docker Compose (recommended)

```bash
cd backend
docker compose up --build
```

Services:
- API: http://localhost:3000
- MinIO console: http://localhost:9001 (minioadmin / minioadmin)
- PostgreSQL: localhost:5433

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
