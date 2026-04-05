# One End-to-End Flow With Postman And cURL

This is the exact happy-path flow for one property:

1. start platform
2. log in as agent
3. create property
4. upload media
5. update property with media URLs and set it `ACTIVE`
6. verify it appears on home/search
7. log in as buyer
8. create enquiry
9. optionally schedule visit
10. start purchase journey
11. update docs and legal tasks
12. record milestone payments
13. complete registration

## Base Variables

Use these in Postman Environment or as shell variables.

```bash
BASE_URL=http://localhost:8080
AGENT_MOBILE=9876543210
BUYER_MOBILE=9876500000
```

Recommended Postman variables:

- `baseUrl`
- `agentMobile`
- `buyerMobile`
- `agentOtp`
- `buyerOtp`
- `agentToken`
- `buyerToken`
- `agentId`
- `buyerId`
- `propertyId`
- `photo1Url`
- `photo2Url`
- `docUrl`
- `videoUrl`
- `enquiryId`
- `visitId`
- `journeyId`

## Step 0. Start The System

```powershell
cd D:\Dream\kadapa-property-platform-windows
docker-compose up --build
```

Wait until these are up:

- web: `http://localhost:3000`
- admin: `http://localhost:3001`
- gateway: `http://localhost:8080`

## Step 1. Send OTP For Agent

```bash
curl -X POST "$BASE_URL/api/v1/auth/otp/send" \
  -H "Content-Type: application/json" \
  -d '{
    "mobile": "9876543210"
  }'
```

Local/dev response usually includes `devOtp`:

```json
{
  "message": "OTP sent successfully",
  "devOtp": "123456"
}
```

Postman:

- save `devOtp` into `agentOtp`

## Step 2. Verify OTP For Agent

```bash
curl -X POST "$BASE_URL/api/v1/auth/otp/verify" \
  -H "Content-Type: application/json" \
  -d '{
    "mobile": "9876543210",
    "otp": "123456",
    "role": "AGENT",
    "name": "Ravi Agent"
  }'
```

Save:

- `accessToken` -> `agentToken`
- `userId` -> `agentId`

## Step 3. Create Property

Important:

- property starts as `PENDING_REVIEW`
- it will not show in search or accept enquiry until we make it `ACTIVE`

```bash
curl -X POST "$BASE_URL/api/v1/properties" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "Content-Type: application/json" \
  -d '{
    "title": "240 sq.yd Corner Plot in Kadapa",
    "description": "Road-facing residential plot near main road.",
    "type": "PLOT",
    "price": 4200000,
    "areaSqyd": 240,
    "latitude": 14.4752,
    "longitude": 78.8233,
    "address": "Plot 18, Teachers Colony",
    "landmark": "Near Main Road",
    "area": "Teachers Colony",
    "mandal": "Kadapa",
    "district": "YSR Kadapa",
    "sellerId": "seller-001",
    "reraNumber": "RERA-2026-001",
    "dharaniPattaNumber": "PATTA-9981",
    "amenities": "30ft road,corner plot,clear title",
    "bedrooms": 0,
    "bathrooms": 0,
    "furnished": false,
    "facingDirection": "EAST"
  }'
```

Save:

- `id` -> `propertyId`

## Step 4. Upload Photos

```bash
curl -X POST "$BASE_URL/api/v1/media/photos/$PROPERTY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -F "files=@/absolute/path/photo1.jpg" \
  -F "files=@/absolute/path/photo2.jpg"
```

Response:

```json
{
  "uploaded": [
    "https://cdn.example.com/photo1.jpg",
    "https://cdn.example.com/photo2.jpg"
  ],
  "errors": []
}
```

Save:

- first uploaded URL -> `photo1Url`
- second uploaded URL -> `photo2Url`

## Step 5. Upload Video

```bash
curl -X POST "$BASE_URL/api/v1/media/video/$PROPERTY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -F "file=@/absolute/path/walkthrough.mp4"
```

Save:

- `url` -> `videoUrl`

## Step 6. Upload Legal Document

```bash
curl -X POST "$BASE_URL/api/v1/media/document/$PROPERTY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -F "file=@/absolute/path/encumbrance-certificate.pdf"
```

Save:

- `url` -> `docUrl`

## Step 7. Update Property With Media URLs And Publish It

Important:

- media upload does not automatically write back into property record
- you must update the property manually
- set `status` to `ACTIVE` here

```bash
curl -X PUT "$BASE_URL/api/v1/properties/$PROPERTY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "Content-Type: application/json" \
  -d "{
    \"status\": \"ACTIVE\",
    \"thumbnailUrl\": \"$PHOTO1_URL\",
    \"mediaUrls\": \"[\\\"$PHOTO1_URL\\\",\\\"$PHOTO2_URL\\\",\\\"$VIDEO_URL\\\",\\\"$DOC_URL\\\"]\"
  }"
```

At this point the property is live.

## Step 8. Verify It On Home

This checks the homepage payload used by the portal.

```bash
curl "$BASE_URL/api/v1/properties/portal/home?featuredLimit=6&recentLimit=8&localityLimit=6"
```

Check that your property appears in:

- `recentListings`

Note:

- homepage `featuredListings` needs `featured=true`
- there is no public API in this repo to mark a property featured

## Step 9. Verify It In Search

```bash
curl "$BASE_URL/api/v1/properties/search?mandal=Kadapa&type=PLOT&maxPrice=5000000&page=0&size=20"
```

Also verify direct detail:

```bash
curl "$BASE_URL/api/v1/properties/$PROPERTY_ID"
```

## Step 10. Send OTP For Buyer

```bash
curl -X POST "$BASE_URL/api/v1/auth/otp/send" \
  -H "Content-Type: application/json" \
  -d '{
    "mobile": "9876500000"
  }'
```

Save `devOtp` into `buyerOtp`.

## Step 11. Verify OTP For Buyer

```bash
curl -X POST "$BASE_URL/api/v1/auth/otp/verify" \
  -H "Content-Type: application/json" \
  -d '{
    "mobile": "9876500000",
    "otp": "123456",
    "role": "BUYER",
    "name": "Siva Buyer"
  }'
```

Save:

- `accessToken` -> `buyerToken`
- `userId` -> `buyerId`

## Step 12. Buyer Creates Enquiry

```bash
curl -X POST "$BASE_URL/api/v1/enquiries" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "Content-Type: application/json" \
  -d "{
    \"propertyId\": \"$PROPERTY_ID\",
    \"buyerName\": \"Siva Buyer\",
    \"buyerMobile\": \"$BUYER_MOBILE\",
    \"message\": \"I want to proceed with this property.\",
    \"sourcePage\": \"PROPERTY_DETAIL\",
    \"intentType\": \"ENQUIRE\"
  }"
```

Save:

- `id` -> `enquiryId`

## Step 13. Optional Visit Scheduling

Check availability:

```bash
curl "$BASE_URL/api/v1/visits/property/$PROPERTY_ID/availability"
```

Schedule visit:

```bash
curl -X POST "$BASE_URL/api/v1/visits" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "Content-Type: application/json" \
  -d "{
    \"enquiryId\": \"$ENQUIRY_ID\",
    \"scheduledAt\": \"2026-04-10T10:30:00\"
  }"
```

Save:

- `id` -> `visitId`

## Step 14. Get Purchase Feature Flags

```bash
curl "$BASE_URL/api/v1/properties/features"
```

You want:

```json
{
  "purchaseJourneyEnabled": true
}
```

## Step 15. Start Purchase Journey

```bash
curl -X POST "$BASE_URL/api/v1/properties/$PROPERTY_ID/purchase-journey" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "X-User-Role: BUYER" \
  -H "Content-Type: application/json" \
  -d "{
    \"enquiryId\": \"$ENQUIRY_ID\",
    \"agreedPrice\": 4000000,
    \"agreementTargetDate\": \"2026-04-12\",
    \"registrationTargetDate\": \"2026-04-30\",
    \"notificationsEnabled\": true,
    \"nextAction\": \"Finalize agreement, verify title documents, and prepare the first 25 percent milestone.\"
  }"
```

Save:

- `id` -> `journeyId`

## Step 16. Fetch Journey

Buyer:

```bash
curl "$BASE_URL/api/v1/properties/$PROPERTY_ID/purchase-journey" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "X-User-Role: BUYER"
```

Agent pipeline:

```bash
curl "$BASE_URL/api/v1/properties/purchase-journeys/mine" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT"
```

## Step 17. Update Deal Workspace

Agent can refine dates or next action:

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{
    "stage": "AGREEMENT",
    "nextAction": "Collect KYC, title deed, tax receipts, and agreement draft for signing."
  }'
```

## Step 18. Mark Document Checklist Items Ready

Examples:

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/documents/sale_agreement" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY","note":"Agreement draft shared with buyer."}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/documents/title_deed" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY","note":"Seller title deed verified."}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/documents/encumbrance_certificate" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/documents/identity_kyc" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "X-User-Role: BUYER" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/documents/tax_receipts" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

## Step 19. Mark Legal Tasks Ready

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/legal/title_chain" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/legal/layout_approval" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/legal/payment_terms" \
  -H "Authorization: Bearer $BUYER_TOKEN" \
  -H "X-User-Id: $BUYER_ID" \
  -H "X-User-Role: BUYER" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/legal/registration_slot" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"READY"}'
```

## Step 20. Record Payment Milestones

The system creates these milestone keys:

- `booking_advance`
- `agreement_signing`
- `legal_clearance`
- `registration_release`

First milestone:

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/milestones/booking_advance" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID","note":"25 percent booking advance received."}'
```

Reminder example for next milestone:

```bash
curl -X POST "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/milestones/agreement_signing/reminder" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT"
```

Mark remaining milestones paid:

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/milestones/agreement_signing" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/milestones/legal_clearance" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID"}'
```

```bash
curl -X PATCH "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/milestones/registration_release" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT" \
  -H "Content-Type: application/json" \
  -d '{"status":"PAID"}'
```

## Step 21. Complete Registration

This succeeds only if:

- required docs are `READY`
- required legal tasks are `READY`
- all milestones are `PAID`

```bash
curl -X POST "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID/complete" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT"
```

Expected result:

- purchase journey status becomes `COMPLETED`
- property status becomes `SOLD`

## Step 22. Verify Final State

Journey:

```bash
curl "$BASE_URL/api/v1/properties/purchase-journeys/$JOURNEY_ID" \
  -H "Authorization: Bearer $AGENT_TOKEN" \
  -H "X-User-Id: $AGENT_ID" \
  -H "X-User-Role: AGENT"
```

Property:

```bash
curl "$BASE_URL/api/v1/properties/$PROPERTY_ID"
```

You should see:

- journey `stage = COMPLETED`
- journey `status = COMPLETED`
- property `status = SOLD`

## Postman Tips

### Authorization

For authenticated requests:

- Type: `Bearer Token`
- Token: `{{agentToken}}` or `{{buyerToken}}`

### Required Headers

Most write APIs also need:

- `X-User-Id: {{agentId}}` or `{{buyerId}}`

Purchase journey APIs should also include:

- `X-User-Role: AGENT` or `BUYER`

### Suggested Postman Test Snippets

Store property id:

```javascript
pm.environment.set("propertyId", pm.response.json().id);
```

Store auth token and user id:

```javascript
const body = pm.response.json();
pm.environment.set("agentToken", body.accessToken);
pm.environment.set("agentId", body.userId);
```

Store enquiry id:

```javascript
pm.environment.set("enquiryId", pm.response.json().id);
```

Store journey id:

```javascript
pm.environment.set("journeyId", pm.response.json().id);
```
