# Core Flow Only

This is the smallest useful setup for the main buyer and agent journey in this repo:

- login with OTP
- create property listing
- upload photos or documents
- browse and search listings
- raise enquiry
- schedule site visit
- start and update purchase journey

## Start Only These Services

Required infrastructure:

- PostgreSQL
- Redis

Required backend services:

- `user-service`
- `property-service`
- `media-service`
- `enquiry-service`
- `visit-service`

Required frontend:

- `frontend/web`

Not required for this flow:

- `api-gateway`
- `search-service`
- `notification-service`
- `payment-service`
- `alert-service`
- `analytics-service`
- `review-service`
- `audit-service`
- `kafka`
- `zookeeper`
- `elasticsearch`
- `frontend/admin`

Use [start-core-flow.bat](/D:/Dream/kadapa-property-platform-windows/windows-scripts/start-core-flow.bat) to launch the minimal stack on Windows.

## End-To-End Example

The examples below use direct service ports because the web dev server proxies to them in development.

### 1. Register Agent

Send OTP:

```bash
curl -X POST http://localhost:8081/api/v1/auth/otp/send ^
  -H "Content-Type: application/json" ^
  -d "{\"mobile\":\"9876543210\"}"
```

In dev mode the response includes `devOtp`.

Verify OTP and create the agent account:

```bash
curl -X POST http://localhost:8081/api/v1/auth/otp/verify ^
  -H "Content-Type: application/json" ^
  -d "{\"mobile\":\"9876543210\",\"otp\":\"123456\",\"role\":\"AGENT\",\"name\":\"Demo Agent\"}"
```

Save:

- `accessToken`
- `userId`

### 2. Create Property

```bash
curl -X POST http://localhost:8082/api/v1/properties ^
  -H "Authorization: Bearer <agent-access-token>" ^
  -H "X-User-Id: <agent-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"title\":\"200 sqyd Plot in Gandhinagar\",\"type\":\"PLOT\",\"price\":2500000,\"areaSqyd\":200,\"latitude\":14.4674,\"longitude\":79.3218,\"address\":\"Plot No 45, Gandhinagar\",\"area\":\"Gandhinagar\",\"mandal\":\"Kadapa\",\"district\":\"YSR Kadapa\"}"
```

Save the returned property `id`.

### 3. Upload Photo

```bash
curl -X POST http://localhost:8083/api/v1/media/photos/<property-id> ^
  -H "Authorization: Bearer <agent-access-token>" ^
  -H "X-User-Id: <agent-user-id>" ^
  -F "files=@D:/Dream/kadapa-property-platform-windows/test-photo1.jpg"
```

### 4. Public Search

```bash
curl "http://localhost:8082/api/v1/properties/search?mandal=Kadapa&type=PLOT&page=0&size=20"
```

### 5. Register Buyer

Repeat the OTP flow on `8081`, but use:

```json
{"mobile":"9876543211","otp":"<buyer-otp>","role":"BUYER","name":"Demo Buyer"}
```

Save buyer `accessToken` and `userId`.

### 6. Create Enquiry

```bash
curl -X POST http://localhost:8085/api/v1/enquiries ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"propertyId\":\"<property-id>\",\"buyerName\":\"Demo Buyer\",\"buyerMobile\":\"9876543211\",\"message\":\"I want to visit this plot this week.\",\"intentType\":\"BOOK_VISIT\"}"
```

Save the enquiry `id`.

### 7. Schedule Site Visit

```bash
curl -X POST http://localhost:8087/api/v1/visits ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"enquiryId\":\"<enquiry-id>\",\"scheduledAt\":\"2026-04-06T11:00:00\",\"buyerName\":\"Demo Buyer\",\"buyerMobile\":\"9876543211\"}"
```

### 8. Start Purchase Journey

```bash
curl -X POST http://localhost:8082/api/v1/properties/<property-id>/purchase-journey ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"enquiryId\":\"<enquiry-id>\",\"agreedPrice\":2450000,\"agreementTargetDate\":\"2026-04-10\",\"registrationTargetDate\":\"2026-04-30\"}"
```

Save the purchase journey `id`.

### 9. Mark Milestone Ready

```bash
curl -X PATCH http://localhost:8082/api/v1/properties/purchase-journeys/<journey-id>/documents/title_deed ^
  -H "Authorization: Bearer <agent-access-token>" ^
  -H "X-User-Id: <agent-user-id>" ^
  -H "X-User-Role: AGENT" ^
  -H "Content-Type: application/json" ^
  -d "{\"status\":\"READY\",\"note\":\"Verified ownership copy uploaded.\"}"
```

### 10. Complete Journey

```bash
curl -X POST http://localhost:8082/api/v1/properties/purchase-journeys/<journey-id>/complete ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>" ^
  -H "Content-Type: application/json"
```

This automatically marks the property as `SOLD`.
