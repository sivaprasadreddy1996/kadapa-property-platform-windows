# Kadapa Property Platform

Full-stack property listing and management platform for YSR Kadapa District, Andhra Pradesh.

**Stack:** React 19 + Vite 7 · Spring Boot 3 Microservices · PostgreSQL · Redis · Apache Kafka · Cloudflare R2 · Docker

---

## Key Docs

- End-to-end runbook: `docs/end-to-end-runbook.md`
- One full Postman/cURL flow: `docs/postman-end-to-end-one-flow.md`
- Full host-property to registration OpenAPI spec: `docs/openapi/kadapa-end-to-end-platform.yaml`
- Portal-facing OpenAPI spec: `docs/openapi/kadapa-portal-backend.yaml`
- Backend execution notes: `docs/backend-execution-document.md`

Manual frontend development ports:

- Buyer web: `http://localhost:5173`
- Admin: `http://localhost:5174`

Docker Compose frontend ports:

- Buyer web: `http://localhost:3000`
- Admin: `http://localhost:3001`

## Architecture

```
Clients (React Web + React Native + Agent App)
         │
   Cloudflare CDN
         │
   API Gateway :8080  (Spring Cloud Gateway — JWT auth, rate limiting)
         │
   ┌─────┴──────────────────────────────────────┐
   │                                            │
user-service :8081    property-service :8082    media-service :8083
notification-service :8086                      (+ more services)
         │
   Apache Kafka (event bus)
         │
   PostgreSQL · Redis · Cloudflare R2
```

---

## Prerequisites

Install these before starting:

| Tool | Version | Download |
|------|---------|----------|
| Java JDK | 17+ | https://adoptium.net |
| Maven | 3.9+ | https://maven.apache.org |
| Node.js | 20+ | https://nodejs.org |
| Docker Desktop | Latest | https://docker.com/products/docker-desktop |
| Git | Any | https://git-scm.com |

---

## Quick Start (Recommended — Docker Compose)

### Step 1 — Clone and configure

```bash
# Clone the project
git clone <your-repo-url>
cd kadapa-property-platform

# Copy environment file
cp .env.example .env

# Edit .env and add your API keys (MSG91, Cloudflare R2)
# For first run, defaults work fine for testing
```

### Step 2 — Start everything with Docker Compose

```bash
docker-compose up --build
```

This starts:
- PostgreSQL on port 5432
- Redis on port 6379
- Kafka + Zookeeper on port 9092
- Kafka UI on http://localhost:8090
- user-service on http://localhost:8081
- property-service on http://localhost:8082
- media-service on http://localhost:8083
- notification-service on http://localhost:8086
- api-gateway on http://localhost:8080
- React web on http://localhost:3000

**Wait about 2 minutes for all services to start.**

### Step 3 — Open the app

```
http://localhost:3000
```

---

## Manual Start (Without Docker)

Use this if you want to run services individually for development.

### Step 1 — Start infrastructure

```bash
# PostgreSQL
docker run -d --name kadapa-postgres \
  -e POSTGRES_DB=kadapa_property \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 postgres:16-alpine

# Redis
docker run -d --name kadapa-redis \
  -p 6379:6379 redis:7-alpine

# Kafka (single command)
docker run -d --name kadapa-kafka \
  -e KAFKA_ENABLE_KRAFT=yes \
  -e KAFKA_CFG_PROCESS_ROLES=broker,controller \
  -e KAFKA_CFG_CONTROLLER_LISTENER_NAMES=CONTROLLER \
  -e KAFKA_CFG_LISTENERS=PLAINTEXT://0.0.0.0:9092,CONTROLLER://0.0.0.0:9093 \
  -e KAFKA_CFG_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_CFG_CONTROLLER_QUORUM_VOTERS=1@localhost:9093 \
  -e KAFKA_KRAFT_CLUSTER_ID=abcdefghijklmnopqrstuv \
  -p 9092:9092 bitnami/kafka:latest
```

### Step 2 — Run database migrations

```bash
# The init.sql runs automatically when PostgreSQL container starts
# To run manually:
docker exec -i kadapa-postgres psql -U postgres -d kadapa_property \
  < infrastructure/scripts/init.sql
```

### Step 3 — Start each Spring Boot service

Open a separate terminal for each:

```bash
# Terminal 1 — user-service
cd backend/user-service
mvn spring-boot:run

# Terminal 2 — property-service
cd backend/property-service
mvn spring-boot:run

# Terminal 3 — media-service
cd backend/media-service
mvn spring-boot:run

# Terminal 4 — notification-service
cd backend/notification-service
mvn spring-boot:run

# Terminal 5 — api-gateway (start last)
cd backend/api-gateway
mvn spring-boot:run
```

### Step 4 — Start React frontend

```bash
cd frontend/web
npm install
npm run dev
# Opens http://localhost:5173
```

---

## API Reference

All requests go through the API Gateway at `http://localhost:8080`

### Authentication

```bash
# Send OTP
POST /api/v1/auth/otp/send
{ "mobile": "9876543210" }

# Verify OTP (new user — include role and name)
POST /api/v1/auth/otp/verify
{ "mobile": "9876543210", "otp": "123456", "role": "AGENT", "name": "Ravi Kumar" }

# Response
{
  "accessToken": "eyJ...",
  "refreshToken": "eyJ...",
  "userId": "uuid",
  "role": "AGENT",
  "isNewUser": true
}

# Refresh token
POST /api/v1/auth/refresh
{ "refreshToken": "eyJ..." }
```

### Properties

```bash
# Create property (requires AGENT role)
POST /api/v1/properties
Authorization: Bearer <token>
{
  "title": "200 sq.yd Plot in Gandhinagar",
  "type": "PLOT",
  "price": 2500000,
  "areaSqyd": 200,
  "latitude": 14.4674,
  "longitude": 79.3218,
  "address": "Plot No. 45, Gandhinagar",
  "area": "Gandhinagar",
  "mandal": "Kadapa"
}

# Search properties (public)
GET /api/v1/properties/search?mandal=Kadapa&type=PLOT&maxPrice=3000000&page=0&size=20

# Get nearby (public)
GET /api/v1/properties/nearby?lat=14.4674&lng=79.3218&radiusKm=5

# Get property by ID (public)
GET /api/v1/properties/{id}

# Get featured (public)
GET /api/v1/properties/featured

# Update property (agent only)
PUT /api/v1/properties/{id}
Authorization: Bearer <token>

# Mark as sold (agent only)
PATCH /api/v1/properties/{id}/sold
Authorization: Bearer <token>
```

### Media Upload

```bash
# Upload photos (after property is created)
POST /api/v1/media/photos/{propertyId}
Authorization: Bearer <token>
Content-Type: multipart/form-data
files: [photo1.jpg, photo2.jpg, ...]

# Upload video
POST /api/v1/media/video/{propertyId}
Authorization: Bearer <token>
Content-Type: multipart/form-data
file: video.mp4

# Upload document (patta/EC/layout approval)
POST /api/v1/media/document/{propertyId}
Authorization: Bearer <token>
Content-Type: multipart/form-data
file: patta.pdf
```

---

## Configuration

### Set up MSG91 (SMS/OTP)

1. Register at https://msg91.com
2. Create OTP template
3. Add to `.env`:
   ```
   MSG91_AUTH_KEY=your_key
   MSG91_TEMPLATE_ID=your_template
   ```

### Set up Cloudflare R2 (Media Storage)

1. Go to https://dash.cloudflare.com → R2
2. Create bucket named `kadapa-property-media`
3. Create API token with R2 read+write permissions
4. Add to `.env`:
   ```
   R2_ACCESS_KEY=your_access_key
   R2_SECRET_KEY=your_secret_key
   R2_ENDPOINT=https://YOUR_ACCOUNT_ID.r2.cloudflarestorage.com
   R2_PUBLIC_URL=https://pub-XXXXX.r2.dev
   ```

### Set up Firebase FCM (Push Notifications)

1. Go to https://console.firebase.google.com
2. Create project → Project Settings → Service Accounts
3. Download `firebase-service-account.json`
4. Place it in `backend/notification-service/src/main/resources/`

---

## Project Structure

```
kadapa-property-platform/
├── backend/
│   ├── api-gateway/           Spring Cloud Gateway — single entry point
│   ├── user-service/          OTP login, JWT, roles, KYC
│   ├── property-service/      Listings CRUD, geo-search, price history
│   ├── media-service/         Photo/video upload to Cloudflare R2
│   └── notification-service/  SMS, push, WhatsApp via Kafka events
├── frontend/
│   └── web/                   React 18 web app
│       ├── src/
│       │   ├── api/           Axios API client
│       │   ├── components/    Reusable components
│       │   ├── pages/         Route-level pages
│       │   ├── store/         Zustand state management
│       │   ├── i18n/          English + Telugu translations
│       │   └── styles/        Global CSS
│       └── public/
├── infrastructure/
│   └── scripts/init.sql       PostgreSQL schema + seed data
├── docker-compose.yml         Full local environment
├── .env.example               Environment variables template
└── README.md
```

---

## Development Tips

**Check service health:**
```bash
curl http://localhost:8081/actuator/health  # user-service
curl http://localhost:8082/actuator/health  # property-service
curl http://localhost:8080/actuator/health  # api-gateway
```

**View Kafka topics and messages:**
```
http://localhost:8090  (Kafka UI)
```

**View PostgreSQL:**
```bash
docker exec -it kadapa-postgres psql -U postgres -d kadapa_property
\dt          # list tables
\q           # quit
```

**In DEV mode, OTP is printed to service logs** (no SMS sent):
```bash
docker logs kadapa-user-service | grep "DEV MODE"
# [DEV MODE] OTP for ...3210: 847291
```

---

## Deployment (Production)

### Railway.app (Recommended — cheapest)

```bash
# Install Railway CLI
npm install -g @railway/cli

# Login
railway login

# Create project
railway init

# Deploy each service
cd backend/user-service && railway up
cd backend/property-service && railway up
# etc.
```

### Cloudflare Pages (Frontend)

```bash
cd frontend/web
npm run build
# Upload `dist/` folder to Cloudflare Pages
# Or connect GitHub repo for automatic deploys
```

### Environment variables for production

Set these in your hosting provider's dashboard:
- `JWT_SECRET` — generate with: `openssl rand -base64 32`
- `MSG91_AUTH_KEY`, `MSG91_TEMPLATE_ID`
- `R2_ACCESS_KEY`, `R2_SECRET_KEY`, `R2_ENDPOINT`, `R2_BUCKET`
- `DB_URL`, `DB_USER`, `DB_PASS` — from Supabase or Neon

---

## Monthly Cost Estimate

| Service | Provider | Cost |
|---------|----------|------|
| Frontend hosting | Cloudflare Pages | Free |
| Backend (4 services) | Railway.app | ~₹1,700/month |
| Database | Supabase free tier | Free (up to 500MB) |
| Media storage | Cloudflare R2 | ~₹200/month (50GB) |
| Cache | Upstash Redis | Free tier |
| SMS/OTP | MSG91 | ~₹500/month |
| **Total** | | **~₹2,400–4,000/month** |

---

## Roadmap

- **Phase 1 (Now):** User auth + property listings + media upload + web app
- **Phase 2:** Enquiry service + agent notifications + React Native app
- **Phase 3:** Search alerts + visit scheduling + Telugu voice search
- **Phase 4:** Payments (Razorpay) + featured listings + analytics dashboard
- **Phase 5:** AI price estimator + Dharani integration + loan referrals

---

## Support

Built for Kadapa, Andhra Pradesh.
For issues, check service logs: `docker-compose logs -f <service-name>`
