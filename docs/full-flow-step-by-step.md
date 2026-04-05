# Full Flow Step-By-Step

This guide walks through one complete demo flow on your local machine using:

- PostgreSQL 18 on `localhost:5433`
- Redis on `localhost:6379`
- the minimal backend stack
- the buyer web app on `http://localhost:5173`

## What This Covers

The flow below covers:

1. start required infrastructure
2. start only the services needed for the main process
3. log in as an agent
4. create a property listing
5. activate the listing so buyers can see it
6. log in as a buyer
7. search and open the property
8. send enquiry or request visit
9. start the purchase journey
10. complete the deal workflow from the agent side

## Required Services

Only these are needed:

- PostgreSQL 18
- Redis
- `user-service`
- `property-service`
- `media-service`
- `enquiry-service`
- `visit-service`
- `frontend/web`

You do not need:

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

## Before You Start

Make sure:

- PostgreSQL 18 is installed and running on `localhost:5433`
- Redis is running on `localhost:6379`
- no leftover old Java services are holding stale DB connections

If needed, stop all Java services first:

```bat
D:\Dream\kadapa-property-platform-windows\windows-scripts\stop-all-services.bat
```

## Step 1: Prepare the Database

Run:

```bat
cd /d D:\Dream\kadapa-property-platform-windows\windows-scripts
setup-database.bat
```

This creates and seeds the `kadapa_property` database in PostgreSQL 18.

The script now uses PostgreSQL 18 defaults from:

- [set-env.bat](/D:/Dream/kadapa-property-platform-windows/windows-scripts/set-env.bat)
- [setup-database.bat](/D:/Dream/kadapa-property-platform-windows/windows-scripts/setup-database.bat)

## Step 2: Start the Core Flow Stack

Run:

```bat
cd /d D:\Dream\kadapa-property-platform-windows\windows-scripts
start-core-flow.bat
```

This starts:

- `user-service` on `8081`
- `property-service` on `8082`
- `media-service` on `8083`
- `enquiry-service` on `8085`
- `visit-service` on `8087`
- web app on `5173`

Open:

```text
http://localhost:5173
```

## Step 3: Log In As Agent

In your normal browser:

1. Open `http://localhost:5173/login`
2. Enter mobile number `9876543210`
3. Click `Send OTP`
4. Use the OTP shown in the toast
5. If asked to register, choose role `AGENT`
6. Enter a name such as `Demo Agent`
7. Finish login

After login you should land on:

```text
/agent/dashboard
```

## Step 4: Create a Property Listing

From the agent dashboard:

1. Click `Add Property`
2. Fill basic info
3. Fill location
4. Upload one or two photos
5. Submit the listing

Suggested demo values:

- title: `200 sqyd Plot in Gandhinagar`
- type: `PLOT`
- price: `2500000`
- areaSqyd: `200`
- address: `Plot No 45, Gandhinagar`
- area: `Gandhinagar`
- mandal: `Kadapa`
- district: `YSR Kadapa`
- latitude: `14.4674`
- longitude: `79.3218`

## Step 5: Activate the Listing

Important:

New listings are saved as `PENDING_REVIEW`, and public search only shows `ACTIVE` listings.

So after creating the listing, you must activate it.

### 5.1 Get the Property ID

Open the listing from the dashboard and copy the ID from the URL:

```text
http://localhost:5173/property/<property-id>
```

### 5.2 Get Agent Token and User ID

In the agent browser, open DevTools Console and run:

```js
localStorage.getItem('accessToken')
```

and:

```js
JSON.parse(localStorage.getItem('kadapa-auth')).state.user.userId
```

Save:

- `accessToken`
- `userId`

### 5.3 Activate with curl

Replace placeholders and run:

```bat
curl -X PUT http://localhost:8082/api/v1/properties/<property-id> ^
  -H "Authorization: Bearer <agent-access-token>" ^
  -H "X-User-Id: <agent-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"status\":\"ACTIVE\"}"
```

Now the property can appear in buyer search.

## Step 6: Log In As Buyer

Use an incognito window or a different browser.

Then:

1. Open `http://localhost:5173/login`
2. Enter mobile number `9876543211`
3. Click `Send OTP`
4. Use the OTP shown in the toast
5. If asked to register, choose `BUYER`
6. Enter a name such as `Demo Buyer`

## Step 7: Search and Open the Property

In the buyer browser:

1. Search for the property
2. Open the property detail page

If search is not easy to find from the UI, you can open the property directly:

```text
http://localhost:5173/property/<property-id>
```

## Step 8: Send Enquiry

On the property page:

1. Click `Send enquiry` or `Request visit`
2. Submit the modal

This creates a record in `enquiry-service`.

## Step 9: Start the Purchase Journey

Still on the buyer property page:

1. Click `Start End-To-End Purchase Workflow`
2. Set values such as:
   - agreed price: `2450000`
   - agreement target: one week from today
   - registration target: one month from today
3. Click `Start purchase journey`

That creates the deal workspace.

## Step 10: Open the Deal As Agent

Go back to the agent browser:

1. Open `/agent/dashboard`
2. In the `Deal pipeline` section, find the active deal
3. Click `Open deal workspace`

## Step 11: Complete the Deal Workflow

Inside the deal workspace:

1. In `Documents`, mark required items as `READY`
2. In `Legal flow`, mark required items as `READY`
3. In `Milestone payments`, mark all 4 milestones as `Paid`
4. Click `Mark registration complete`

After this:

- the purchase journey becomes completed
- the property is marked `SOLD`

## Optional Step 12: Test Actual Visit Scheduling API

The current web UI sends a visit request through enquiry, but the direct `/api/v1/visits` scheduling flow is not fully wired into the frontend.

If you want to test the visit-service endpoint too:

### 12.1 Get Buyer Token and User ID

From the buyer browser console:

```js
localStorage.getItem('accessToken')
```

and:

```js
JSON.parse(localStorage.getItem('kadapa-auth')).state.user.userId
```

### 12.2 Get Enquiry ID

Use the buyer’s enquiry list:

```bat
curl http://localhost:8085/api/v1/enquiries/buyer/mine ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>"
```

Copy the enquiry `id`.

### 12.3 Schedule Visit

Use a future timestamp at least 2 hours ahead:

```bat
curl -X POST http://localhost:8087/api/v1/visits ^
  -H "Authorization: Bearer <buyer-access-token>" ^
  -H "X-User-Id: <buyer-user-id>" ^
  -H "Content-Type: application/json" ^
  -d "{\"enquiryId\":\"<enquiry-id>\",\"scheduledAt\":\"2026-04-06T11:00:00\",\"buyerName\":\"Demo Buyer\",\"buyerMobile\":\"9876543211\"}"
```

## Troubleshooting

### Problem: `too many clients already`

Cause:

- too many old Java services are still connected to PostgreSQL

Fix:

1. stop old Java services
2. restart only the minimal stack
3. keep using PostgreSQL 18 on `5433`

### Problem: buyer cannot find property

Cause:

- property is still `PENDING_REVIEW`

Fix:

- run the activation `PUT /api/v1/properties/<id>` step and set status to `ACTIVE`

### Problem: OTP not received

In local dev mode, the OTP is shown directly in the UI toast.

### Problem: wrong database is being used

This repo is now configured to default to:

```text
jdbc:postgresql://localhost:5433/kadapa_property
```

That is PostgreSQL 18 on your machine.

## Quick Checklist

- database created in PostgreSQL 18
- Redis running
- core flow services started
- agent logged in
- property created
- property activated
- buyer logged in
- enquiry sent
- purchase journey started
- agent completed documents, legal tasks, milestones
- registration marked complete
