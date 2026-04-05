# Kadapa Property Platform End-to-End Runbook

## What This Covers

This runbook explains how to:

- start the full platform locally
- log in as an agent or seller
- host a property listing
- upload photos, videos, and legal documents
- let a buyer enquire and move into the purchase workflow
- complete the agreement, legal, payment, and registration journey
- find the OpenAPI and Swagger documentation

## Main URLs

### Docker Compose URLs

| App / Service | URL |
|---|---|
| Buyer web app | `http://localhost:3000` |
| Admin app | `http://localhost:3001` |
| API Gateway | `http://localhost:8080` |
| User service Swagger | `http://localhost:8081/swagger-ui.html` |
| Property service Swagger | `http://localhost:8082/swagger-ui.html` |
| Gateway Swagger | `http://localhost:8080/swagger-ui.html` |
| Kafka UI | `http://localhost:9095` |

### Manual Frontend Dev URLs

| App | URL |
|---|---|
| Buyer web app | `http://localhost:5173` |
| Admin app | `http://localhost:5174` |

## Fastest Way To Start Everything

From the workspace root:

```powershell
cd D:\Dream\kadapa-property-platform-windows
docker-compose up --build
```

This starts:

- PostgreSQL
- Redis
- Kafka
- Elasticsearch
- API Gateway
- all Spring Boot services
- buyer web app
- admin app

## Manual Development Start

Use this when you want live frontend development with Vite and separate backend terminals.

### 1. Start infra only

```powershell
cd D:\Dream\kadapa-property-platform-windows
docker-compose up -d postgres redis zookeeper kafka kafka-ui elasticsearch
```

### 2. Start backend services

Use a workspace-local Maven repo to avoid local cache issues:

```powershell
cd D:\Dream\kadapa-property-platform-windows\backend\user-service
mvn.cmd "-Dmaven.repo.local=D:/Dream/kadapa-property-platform-windows/.m2/repository" spring-boot:run
```

Start these services in separate terminals:

1. `backend/user-service`
2. `backend/property-service`
3. `backend/media-service`
4. `backend/enquiry-service`
5. `backend/visit-service`
6. `backend/notification-service`
7. `backend/api-gateway`

Recommended commands:

```powershell
mvn.cmd "-Dmaven.repo.local=D:/Dream/kadapa-property-platform-windows/.m2/repository" spring-boot:run
```

### 3. Start frontend apps

Buyer web:

```powershell
cd D:\Dream\kadapa-property-platform-windows\frontend\web
npm install
npm start
```

Admin:

```powershell
cd D:\Dream\kadapa-property-platform-windows\frontend\admin
npm install
npm start
```

## Required Runtime Flag

The end-to-end closing workflow is controlled by:

```text
FEATURE_PURCHASE_JOURNEY_ENABLED=true
```

In local development this is already defaulted to `true` in:

- `backend/property-service/src/main/resources/application.yml`

## End-to-End Product Flow

### 1. Log in

- Open the buyer web app.
- Sign in with OTP.
- Use role `AGENT` or `SELLER` to host a property.
- Use role `BUYER` to search, enquire, and enter the purchase workflow.

### 2. Host a property listing

From the UI:

1. Log in as `AGENT`, `SELLER`, or `ADMIN`.
2. Open Agent Dashboard.
3. Click `Add Property`.
4. Fill in title, type, price, map coordinates, address, area, mandal, and trust details.
5. Save the listing.

From the API:

```http
POST /api/v1/properties
Authorization: Bearer <token>
X-User-Id: <agentId>
Content-Type: application/json
```

Example body:

```json
{
  "title": "240 sq.yd Corner Plot in Kadapa",
  "description": "Road-facing residential plot with clear access.",
  "type": "PLOT",
  "price": 4200000,
  "areaSqyd": 240,
  "latitude": 14.4752,
  "longitude": 78.8233,
  "address": "Plot 18, Teachers Colony",
  "area": "Teachers Colony",
  "mandal": "Kadapa",
  "district": "YSR Kadapa",
  "sellerId": "seller-uuid",
  "reraNumber": "RERA-2026-001",
  "dharaniPattaNumber": "PATTA-9981",
  "bedrooms": 0,
  "bathrooms": 0,
  "furnished": false
}
```

### 3. Upload listing media and documents

After the property is created, upload:

- photos
- walkthrough video
- legal/supporting documents like EC, patta, approvals

Example endpoints:

- `POST /api/v1/media/photos/{propertyId}`
- `POST /api/v1/media/video/{propertyId}`
- `POST /api/v1/media/document/{propertyId}`

### 4. Buyer searches and shortlists

Buyer flow:

1. Search properties from the homepage or search page.
2. Open property detail.
3. Use `Enquire Now` or `Book Visit`.
4. Submit the enquiry.

Important API:

- `GET /api/v1/properties/search`
- `GET /api/v1/properties/{id}`
- `POST /api/v1/enquiries`
- `POST /api/v1/visits`

### 5. Buyer starts the purchase workflow

Once the buyer decides to proceed:

1. Open the property detail page.
2. Click `Start End-To-End Purchase Workflow`.
3. Confirm agreed price.
4. Set agreement and registration dates.
5. Enable notifications if milestone reminders should be sent.

This creates a purchase journey containing:

- document checklist
- legal checklist
- four 25% payment milestones
- next-action workspace
- registration completion gate

Important API:

- `GET /api/v1/properties/features`
- `POST /api/v1/properties/{propertyId}/purchase-journey`
- `GET /api/v1/properties/{propertyId}/purchase-journey`

### 6. Agent manages the deal pipeline

Agent flow:

1. Open Agent Dashboard.
2. Use the `Deal pipeline` section.
3. Open a buyer deal workspace.
4. Update stages, dates, documents, legal tasks, and milestones.

Important API:

- `GET /api/v1/properties/purchase-journeys/mine`
- `GET /api/v1/properties/purchase-journeys/{journeyId}`
- `PATCH /api/v1/properties/purchase-journeys/{journeyId}`

### 7. Agreement, legal, and payments

Inside the purchase journey workspace:

- mark document steps `PENDING`, `IN_PROGRESS`, or `READY`
- mark legal tasks `PENDING`, `IN_PROGRESS`, or `READY`
- record payment milestones as `PAID`
- send a reminder for the next unpaid milestone

Important API:

- `PATCH /api/v1/properties/purchase-journeys/{journeyId}/documents/{documentKey}`
- `PATCH /api/v1/properties/purchase-journeys/{journeyId}/legal/{taskKey}`
- `PATCH /api/v1/properties/purchase-journeys/{journeyId}/milestones/{milestoneKey}`
- `POST /api/v1/properties/purchase-journeys/{journeyId}/milestones/{milestoneKey}/reminder`

### 8. Complete registration

The workflow can be completed only after:

- required documents are ready
- required legal tasks are ready
- all four payment milestones are marked paid

Completion action:

- `POST /api/v1/properties/purchase-journeys/{journeyId}/complete`

When completed:

- the purchase journey moves to `COMPLETED`
- the property is marked `SOLD`
- completion notifications are emitted

## Swagger And OpenAPI

### Service Swagger UIs

- Gateway: `http://localhost:8080/swagger-ui.html`
- User Service: `http://localhost:8081/swagger-ui.html`
- Property Service: `http://localhost:8082/swagger-ui.html`

### Consolidated OpenAPI Files

Existing portal-oriented spec:

- `docs/openapi/kadapa-portal-backend.yaml`

Full end-to-end listing-to-registration spec:

- `docs/openapi/kadapa-end-to-end-platform.yaml`

You can import the YAML into:

- Swagger Editor
- Postman
- Insomnia
- Stoplight

## Recommended Verification

### Frontend

```powershell
cd D:\Dream\kadapa-property-platform-windows\frontend\web
npm run build
```

### Property service

```powershell
cd D:\Dream\kadapa-property-platform-windows\backend\property-service
mvn.cmd -q "-Dmaven.repo.local=D:/Dream/kadapa-property-platform-windows/.m2/repository" -DskipTests compile
```

### Notification service

```powershell
cd D:\Dream\kadapa-property-platform-windows\backend\notification-service
mvn.cmd -q "-Dmaven.repo.local=D:/Dream/kadapa-property-platform-windows/.m2/repository" -DskipTests compile
```

## Production Notes

- `frontend/web` and `frontend/admin` build to static `dist/` assets and are served through Nginx in Docker.
- API traffic should go through `backend/api-gateway`.
- Keep `FEATURE_PURCHASE_JOURNEY_ENABLED=true` in production if the deal-closing flow should stay active.
- Use real MSG91, Firebase, and R2 credentials before enabling customer traffic.
