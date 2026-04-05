# Backend Execution Document

## Objective

This backend pass aligns the microservice APIs with the new portal-style web experience inspired by 99acres. The main goals were:

- move search/filter logic to the server
- expose homepage-ready portal summary APIs
- expose richer property-detail data for the redesigned listing page
- let enquiry, visit, and wishlist flows work with leaner frontend payloads
- keep listing metrics in sync when buyers enquire, save, or schedule

## Services Changed

### 1. Property Service

Updated files:

- `backend/property-service/src/main/java/com/kadapaproperty/property/controller/PropertyController.java`
- `backend/property-service/src/main/java/com/kadapaproperty/property/service/PropertyService.java`
- `backend/property-service/src/main/java/com/kadapaproperty/property/repository/PropertyRepository.java`
- `backend/property-service/src/main/java/com/kadapaproperty/property/dto/SearchRequest.java`
- new DTOs under `backend/property-service/src/main/java/com/kadapaproperty/property/dto/`

Delivered changes:

- Extended `GET /api/v1/properties/search`
  - supports `q`, `district`, `verifiedOnly`, `featuredOnly`, `furnishedOnly`, `minBedrooms`, `sortBy`
  - server-side search now supports portal-like keyword and sorting behaviour
- Added `GET /api/v1/properties/portal/home`
  - returns summary metrics, category counts, locality insights, featured listings, and recent listings
- Added `GET /api/v1/properties/portal/localities`
  - returns grouped mandal-level locality insight cards
- Added `GET /api/v1/properties/{id}/portal`
  - returns enriched detail payload with parsed media, amenities, document tags, locality market insight, and nearby listings
- Replaced the old fixed-query search behaviour with dynamic JPA specification filtering
- Normalized property-service authorization failures and not-found responses with HTTP status-aware exceptions

### 2. Enquiry Service

Updated files:

- `backend/enquiry-service/src/main/java/com/kadapaproperty/enquiry/dto/CreateEnquiryRequest.java`
- `backend/enquiry-service/src/main/java/com/kadapaproperty/enquiry/entity/Enquiry.java`
- `backend/enquiry-service/src/main/java/com/kadapaproperty/enquiry/service/EnquiryService.java`

Delivered changes:

- `POST /api/v1/enquiries` now supports leaner payloads
  - frontend can send only `propertyId` plus optional buyer message/context
  - backend resolves `agentId`, property title, and property address from the properties table
- Added `sourcePage` and `intentType` capture for portal analytics and downstream workflows
- Enquiry creation now increments `properties.enquiries_count`
- Enquiry errors now return HTTP-aware status responses

### 3. Visit Service

Updated files:

- `backend/visit-service/src/main/java/com/kadapaproperty/visit/controller/VisitController.java`
- `backend/visit-service/src/main/java/com/kadapaproperty/visit/service/VisitService.java`
- `backend/visit-service/src/main/java/com/kadapaproperty/visit/repository/VisitRepository.java`
- new DTO `backend/visit-service/src/main/java/com/kadapaproperty/visit/dto/VisitAvailabilityResponse.java`

Delivered changes:

- `POST /api/v1/visits` now supports scheduling from either:
  - `enquiryId`
  - `propertyId`
- Backend resolves missing property/agent context from `enquiry` and `properties`
- Scheduling a visit now updates the linked enquiry state to `VISIT_SCHEDULED`
- Completing or cancelling a visit also updates the linked enquiry state
- Added `GET /api/v1/visits/property/{propertyId}/availability`
  - public endpoint for schedule widgets to fetch already-busy slots for an agent/property window

### 4. Alert Service

Updated files:

- `backend/alert-service/src/main/java/com/kadapaproperty/alert/controller/AlertController.java`
- `backend/alert-service/src/main/java/com/kadapaproperty/alert/service/AlertService.java`
- new DTOs under `backend/alert-service/src/main/java/com/kadapaproperty/alert/dto/`

Delivered changes:

- Replaced raw request maps with typed DTOs for alerts and wishlist creation
- `POST /api/v1/wishlist` now supports leaner payloads
  - backend resolves missing property title, thumbnail, mandal, and price from `properties`
- Wishlist add/remove now updates `properties.wishlist_count`
- Alert and wishlist failures now return cleaner HTTP status codes

### 5. API Gateway

Updated file:

- `backend/api-gateway/src/main/java/com/kadapaproperty/gateway/filter/JwtAuthFilter.java`

Delivered changes:

- Added new public path handling for:
  - `/api/v1/properties/portal/**`
  - `/api/v1/visits/property/**`

### 6. Bootstrap Schema

Updated file:

- `infrastructure/scripts/init.sql`

Delivered changes:

- Added safe `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` guards so fresh environments match the fields used by the updated services
- This reduces reliance on startup ordering between services that share the same PostgreSQL database

## Gateway-Facing API Additions

### New or expanded endpoints

- `GET /api/v1/properties/search`
- `GET /api/v1/properties/portal/home`
- `GET /api/v1/properties/portal/localities`
- `GET /api/v1/properties/{id}/portal`
- `POST /api/v1/enquiries`
- `POST /api/v1/visits`
- `GET /api/v1/visits/property/{propertyId}/availability`
- `POST /api/v1/alerts`
- `POST /api/v1/wishlist`

## Frontend Integration Notes

The redesigned frontend can now gradually move from client-assembled portal data to backend-backed data:

### Homepage

- use `GET /api/v1/properties/portal/home`
- optional companion call: `GET /api/v1/properties/portal/localities`

### Search page

- use `GET /api/v1/properties/search`
- send:
  - `q`
  - `type`
  - `mandal`
  - `minPrice`
  - `maxPrice`
  - `verifiedOnly`
  - `featuredOnly`
  - `furnishedOnly`
  - `minBedrooms`
  - `sortBy`
  - `page`
  - `size`

### Property detail page

- keep `GET /api/v1/properties/{id}` for the raw listing if needed
- prefer `GET /api/v1/properties/{id}/portal` for the portal-oriented payload

### Enquiry modal

- frontend can now send a reduced payload like:

```json
{
  "propertyId": "property-uuid",
  "message": "Hi, I am interested in this property.",
  "sourcePage": "PROPERTY_DETAIL",
  "intentType": "ENQUIRE"
}
```

### Visit scheduling widget

- fetch busy slots from `GET /api/v1/visits/property/{propertyId}/availability`
- then submit either:

```json
{
  "enquiryId": "enquiry-uuid",
  "scheduledAt": "2026-04-06T10:30:00"
}
```

or

```json
{
  "propertyId": "property-uuid",
  "scheduledAt": "2026-04-06T10:30:00"
}
```

### Wishlist

- frontend can now send:

```json
{
  "propertyId": "property-uuid"
}
```

## Verification

Compiled successfully with a workspace-local Maven repository:

```powershell
mvn.cmd -q "-Dmaven.repo.local=D:/Dream/kadapa-property-platform-windows/.m2/repository" -DskipTests compile
```

Verified services:

- `backend/property-service`
- `backend/enquiry-service`
- `backend/visit-service`
- `backend/alert-service`
- `backend/api-gateway`

## Rollout Sequence

1. Apply `infrastructure/scripts/init.sql` to a fresh or local PostgreSQL environment.
2. Start PostgreSQL and Kafka.
3. Start touched services:
   - `property-service`
   - `enquiry-service`
   - `visit-service`
   - `alert-service`
   - `api-gateway`
4. Verify Swagger/OpenAPI docs on each service or use the consolidated spec in `docs/openapi/kadapa-portal-backend.yaml`.
5. Update frontend API calls to adopt the new portal endpoints where desired.

## Follow-up Recommendation

The backend is now ready for the redesigned experience, but the frontend still has room to switch from locally synthesized portal data to these new APIs. The next clean integration pass should update:

- `frontend/web/src/api/index.js`
- `frontend/web/src/pages/HomePage.jsx`
- `frontend/web/src/pages/SearchPage.jsx`
- `frontend/web/src/pages/PropertyDetailPage.jsx`

so the UI consumes the new portal endpoints directly.
