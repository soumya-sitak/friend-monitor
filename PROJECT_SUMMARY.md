# Friend Monitor — Project Summary

> Reference document for what this project is, what we planned, and what has been built so far.
> Last updated: August 2026

**GitHub:** https://github.com/soumya-sitak/friend-monitor  
**Local path:** `/home/soumya/workspace/friend-monitor`

---

## What We Are Creating

A **mutual-consent monitoring app** for you and one friend. Both people install the app, pair with each other, and explicitly agree to share data. It is **not** one-way surveillance—both users must register, join, and accept pairing.

### Core goals

| Goal | Description |
|------|-------------|
| Privacy-first | Self-hosted backend on your own server—no Firebase, no third-party analytics |
| Mutual consent | Pairing requires invite code + accept step from both sides |
| Friend safety | See each other's live location, battery, notifications, and shared media |
| Transparent sharing | Foreground service notification while location is shared; unpair deletes server data |

### Planned features (product vision)

1. **Live location** — Background updates so your friend sees where you are on a map
2. **Battery health** — Level, charging state, sent with location pings
3. **Call friend** — Opens the **system phone dialer** with friend's number pre-filled; app UI shows saved name (Android cannot silently place calls)
4. **Friend's notifications** — What notifications they receive, shown inside this app only
5. **Voice and images** — Manual record/capture shared with paired friend
6. **E2E encryption** — Sensitive payloads encrypted on device before upload
7. **Real-time updates** — WebSocket push for location, notifications, media

### Important constraints (by design)

- Calls go through the default phone app (`Intent.ACTION_DIAL`), not in-app calling
- Notification access requires manual enable in Android Settings
- Background location requires foreground service + visible notification
- Google Play may scrutinize surveillance-style apps; APK distribution is fine for a 2-person setup

---

## What Has Been Created

### Repository layout

```
friend-monitor/
├── android/          # Kotlin + Jetpack Compose Android app
├── backend/          # Node.js API + Docker Compose
├── README.md         # Setup, API, TLS deployment
└── PROJECT_SUMMARY.md  # This file
```

### Backend (complete — MVP)

| Component | Status | Details |
|-----------|--------|---------|
| Auth | Done | JWT register/login, `/auth/me` |
| Pairing | Done | 6-digit invite, join, accept, status, unpair + delete data |
| Telemetry | Done | Location + battery upload, friend fetch, history |
| Notifications | Done | Encrypted payload storage and listing |
| Media | Done | MinIO upload/download (image, audio) |
| WebSocket | Done | `/live?token=JWT` real-time push |
| Database | Done | PostgreSQL schema (users, pairs, telemetry, notifications, media) |
| Docker Compose | Done | Postgres + MinIO + API |

**Backend tech:** Node.js, Express, `ws`, PostgreSQL, MinIO, bcrypt, JWT

**Default ports:**
- API: `3000`
- Postgres: `5433` (host) → `5432` (container)
- MinIO: `9000` (API), `9001` (console)

### Android app (complete — MVP)

| Feature | Status | Implementation |
|---------|--------|----------------|
| Login / Register | Done | Email + password, display name, optional phone |
| Privacy consent | Done | Onboarding screen, persisted in DataStore |
| Pairing flow | Done | Create code → join → accept |
| Map dashboard | Done | OSMDroid map with friend pin |
| Battery card | Done | Level + charging from friend's telemetry |
| Live updates | Done | WebSocket client for telemetry/notifications/media |
| Location sharing | Done | `LocationSharingService` foreground service |
| Call friend | Done | Dialer intent with friend's phone number |
| Notification listener | Done | `FriendNotificationListener` + encrypted upload |
| Notification feed | Done | Decrypted list in Alerts tab |
| Voice capture | Done | 3-second manual record + upload |
| Photo capture | Done | Camera preview + JPEG upload |
| Media gallery | Done | List + download friend's media |
| Unpair / delete | Done | Settings → wipes server data for pair |
| E2E encryption | Done | AES-GCM for notifications (`E2ECrypto.kt`) |

**Android tech:** Kotlin, Jetpack Compose, Material 3, Retrofit, OkHttp, DataStore, OSMDroid, Play Services Location

**Default API URL:** `http://10.0.2.2:3000` (emulator → host). Change in `android/app/build.gradle.kts` for physical phones.

### Security & privacy (implemented)

- JWT authentication on all protected routes
- Pairing secret / encryption key generated on accept
- Notifications encrypted client-side before upload
- Unpair deletes telemetry, notifications, media, and pair record
- No analytics SDKs
- Cleartext HTTP allowed for local dev (`network_security_config.xml`); remove for production TLS

### Deployment docs

- `README.md` includes Docker Compose quick start, Android Studio setup, and Caddy/Let's Encrypt TLS guide

---

## User Flow (end to end)

1. Both users install the app and register
2. Both accept the privacy consent screen
3. User A creates a 6-digit invite code
4. User B enters the code
5. User A taps **Accept Pairing**
6. Both see the dashboard; location service starts (with permission)
7. User enables notification access in Settings (optional)
8. Either user can unpair and delete all shared data from Settings

---

## How to Run (quick reference)

### Backend

```bash
cd backend
docker compose up --build
# API at http://localhost:3000
```

Requires Docker Desktop with WSL integration, or run Postgres + MinIO manually and `npm install && npm run migrate && npm start`.

### Android

1. Open `android/` in Android Studio (Windows path for WSL: `\\wsl$\Ubuntu\home\soumya\workspace\friend-monitor\android`)
2. Set `API_BASE_URL` to your machine IP for physical devices
3. Build and run on two phones for full testing

---

## API Endpoints (quick reference)

| Method | Path | Purpose |
|--------|------|---------|
| POST | `/auth/register` | Create account |
| POST | `/auth/login` | Login |
| GET | `/auth/me` | Current user |
| POST | `/pairs/invite` | Create invite code |
| POST | `/pairs/join` | Join with code |
| POST | `/pairs/accept` | Accept pairing |
| GET | `/pairs/status` | Pair status + friend info |
| POST | `/pairs/unpair` | Unpair and delete data |
| POST | `/telemetry/location` | Upload location + battery |
| GET | `/telemetry/friend` | Friend's latest telemetry |
| POST | `/notifications` | Upload encrypted notification |
| GET | `/notifications` | Friend's notifications |
| POST | `/media` | Upload image/audio |
| GET | `/media` | List friend's media |
| GET | `/media/:id` | Download media file |
| WS | `/live?token=JWT` | Real-time events |

---

## Possible Future Work (not built yet)

- E2E encryption for media files (metadata only today)
- Background / scheduled voice/image capture (higher permission + policy risk)
- Room DB offline upload queue
- Push notifications (FCM or self-hosted) when friend updates
- Helm chart for Kubernetes deployment (similar to employee-management-system)
- QR code for pairing instead of 6-digit code only
- iOS client
- Multiple friends (currently one active pair per user)
- Production hardening: rate limiting, audit log UI, certificate pinning

---

## Key Decisions Made

| Decision | Why |
|----------|-----|
| Kotlin + Compose | Modern Android default, good for UI-heavy app |
| Self-hosted Node backend | Full data control, matches your existing Node/K8s experience |
| Not extending employee-management-system | That project is unrelated employee CRUD |
| MinIO over cloud S3 | Self-hosted, privacy-aligned |
| OSMDroid over Google Maps | No Maps API key required for dev |
| Mutual pairing with accept | Legal/ethical consent model |
| Foreground service for location | Required by Android for background location |

---

## Related Projects

- **employee-management-system** — Separate repo; React + Node employee CRUD with K8s/Helm/Jenkins. Used as reference for deployment patterns, not code reuse.

---

## Changelog

| Date | Event |
|------|-------|
| Aug 2026 | Initial implementation: full MVP backend + Android app |
| Aug 2026 | Pushed to `git@github.com:soumya-sitak/friend-monitor.git` on `main` |
