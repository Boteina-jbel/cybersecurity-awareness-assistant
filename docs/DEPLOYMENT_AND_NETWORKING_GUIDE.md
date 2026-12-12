# Deployment, Docker Compose & Mobile Networking Guide

**Project:** AI-Powered Cybersecurity Knowledge & Awareness Assistant  
**Date:** 2026-12-07  

---

## 1. Prerequisites

- **Docker Engine** ≥ 24.0 + **Docker Compose v2** (`docker compose version`)
- **Java 21 (LTS)** & **Maven 3.9+** (only required for running backend outside Docker)
- **Node.js 20+** & **npm 10+** + **Expo Go** mobile app (Android/iOS) or Android Emulator
- **Google Gemini API Key** (free developer tier from [Google AI Studio](https://aistudio.google.com/apikey))

---

## 2. Environment Setup (Zero Hardcoded Secrets)

1. Copy the root environment template:
   ```powershell
   Copy-Item .env.example .env
   ```
2. Edit `.env` and populate at minimum:
   - `GEMINI_API_KEY` — your real Google AI Studio key.
   - `JWT_SECRET` — a random Base64 secret ≥ 256 bits (32+ decoded bytes).
   - `POSTGRES_PASSWORD` & `ADMIN_SEED_PASSWORD` — strong passwords.
3. **Security Rule:** `.env` is listed in `.gitignore`. Secrets are injected exclusively at container startup and are **never baked into Docker images or mobile bundles**.

---

## 3. Launching the Docker Compose Stack

```powershell
docker compose up --build -d
```

### Services Orchestrated (`docker-compose.yml`)
| Service | Image | Internal DNS | Host Port | Persistent Volume |
|---|---|---|---|---|
| `postgres` | `postgres:16-alpine` | `postgres:5432` | `5432` | `postgres_data` |
| `chroma` | `chromadb/chroma:1.0.9` | `chroma:8000` | `8000` | `chroma_data` |
| `backend` | Multi-stage `eclipse-temurin:21-jre-alpine` | `backend:8080` | `8080` | `backend_uploads` + RO corpus mount |

### Verify Healthy Startup
```powershell
docker compose ps
curl http://localhost:8080/actuator/health
```
Open Swagger UI in your browser: `http://localhost:8080/swagger-ui.html`.

### Trigger Initial Corpus Ingestion (Idempotent)
1. Authenticate as the seeded admin (`POST /api/v1/auth/login`) to obtain a JWT.
2. Call `POST /api/v1/admin/documents/ingest` with `{ "forceReindex": false }`.
3. Poll `GET /api/v1/admin/ingestion/status` until `status == "COMPLETED"`.

---

## 4. Critical Networking Explanation (Why `localhost` Differs Across Environments)

A frequent pitfall in mobile + Docker engineering is assuming `localhost` means the same machine everywhere. It does **not**:

| Environment | What `localhost` Points To | Correct Backend URL to Use |
|---|---|---|
| **Inside the `backend` Docker Container** | The `backend` container itself — **NOT** PostgreSQL or ChromaDB! | Use Docker Compose service DNS names on `cyber-net`: `postgres:5432` and `http://chroma:8000`. |
| **On Your Windows/macOS Host Machine** | Your host OS (which maps Docker published ports `-p 8080:8080`). | `http://localhost:8080/api/v1` (Swagger: `http://localhost:8080/swagger-ui.html`). |
| **Android Emulator (AVD)** | The Android emulator's own virtual Linux loopback — **NOT** your PC! | `http://10.0.2.2:8080/api/v1` (`10.0.2.2` is the Android emulator's special alias to the host machine). |
| **iOS Simulator (macOS)** | Shares the macOS host loopback interface. | `http://localhost:8080/api/v1`. |
| **Physical Smartphone (Expo Go on Wi-Fi)** | The phone itself — `localhost` and `10.0.2.2` will **both fail**! | Your host PC's **LAN IPv4 address**, e.g. `http://192.168.1.42:8080/api/v1`. Set `EXPO_PUBLIC_API_BASE_URL` in `mobile/.env`, ensure phone and PC are on the same Wi-Fi, and allow TCP port `8080` in Windows Defender Firewall. |

Find your Windows LAN IP with:
```powershell
ipconfig | Select-String "IPv4"
```

---

## 5. Running the Mobile App

```powershell
cd mobile
Copy-Item .env.example .env
# Edit mobile/.env to set EXPO_PUBLIC_API_BASE_URL for your target device
npm install
npx expo start
```

---

## 6. Backup & Recovery Recommendations

### PostgreSQL Backup & Restore
```powershell
# Backup
docker exec cyber-postgres pg_dump -U cyberadmin cyberassistant > backup_postgres.sql

# Restore
Get-Content backup_postgres.sql | docker exec -i cyber-postgres psql -U cyberadmin -d cyberassistant
```

### ChromaDB Backup & Recovery
- Because `chroma_data` is stored in a named Docker volume (`/data`), back up the volume archive or simply **re-run `POST /api/v1/admin/documents/ingest` with `{"forceReindex": true}`** to rebuild ChromaDB deterministically from `cybersecurity-knowledge-base/sources-manifest.json`!

---

## 7. Troubleshooting

- **`410 Gone` from ChromaDB:** Ensure `chromadb/chroma:1.0.9` is paired with Spring AI `1.1.1+` and `CHROMA_TENANT=default_tenant` / `CHROMA_DATABASE=default_database`.
- **`Network Error` in Mobile App:** Verify `mobile/.env` uses `10.0.2.2` (Android Emulator) or your PC's LAN IP (physical phone), and confirm Windows Firewall allows inbound port `8080`.
- **`503 External Service Unavailable` on `/chat/ask`:** Check `GEMINI_API_KEY` in `.env` and inspect container logs via `docker compose logs -f backend`.
