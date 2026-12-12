# BloodLink — Community Blood Donor Registry

A community-driven blood donor registry with emergency request matching.

## Project Structure

```
cmp1/
├── index.html          # Main website (all sections)
├── style.css           # Styling
├── app.js              # Frontend logic
│
├── DonorEligibility.java   # Java: eligibility rules (age, weight, cooldown)
├── DatabaseManager.java    # Java: JDBC/SQLite database layer
├── Main.java               # Java: entry point — runs demo + tests
├── ApiServer.java          # Java: loopback-only backend JSON API
├── FakeEmailInbox.java     # Java: local email capture service for testing
└── BloodDonorDB.sql        # SQL schema + seed data
```

## Run the Website

Just open `index.html` in any browser. No server needed.

## Run the Java Backend

### Prerequisites
- Java 11+
- Download `sqlite-jdbc.jar` from https://github.com/xerial/sqlite-jdbc/releases

### Steps

```bash
# 1. Place sqlite-jdbc.jar in the project folder

# 2. Compile
javac -cp sqlite-jdbc.jar *.java

# 3. Run (Linux/Mac)
java -cp .:sqlite-jdbc.jar Main

# 3. Run (Windows)
java -cp .;sqlite-jdbc.jar Main
```

This will:
- Create `bloodlink.db` (SQLite database)
- Run all eligibility test cases
- Insert sample donors and requests
- Search for matching donors
- Print open emergency requests

## Java Section — Eligibility Rules

| Rule         | Value         |
|--------------|---------------|
| Min age      | 18 years      |
| Max age      | 65 years      |
| Min weight   | 50 kg         |
| Cooldown     | 90 days after last donation |

## Database Tables

| Table                | Purpose                          |
|----------------------|----------------------------------|
| `donors`             | Registered donors                |
| `hospitals`          | Verified hospitals               |
| `emergency_requests` | Blood requests                   |
| `donor_responses`    | Accept/decline per donor         |
| `notifications`      | SMS/email/WhatsApp log           |
| `email_log`          | Email de-duplication and retries |
| `admins`             | Admin users                      |

## Blood Compatibility

- O- is the universal donor
- AB+ is the universal recipient
- The compatibility chart is in the website and enforced in Java

## Java Email API (backend only)

The Java API runs separately from the static website. It binds to `127.0.0.1`
and does not change or connect to `app.js`; the portal will need a later API
integration before browser actions can trigger these endpoints.

### Start

Download `sqlite-jdbc.jar`, then compile from PowerShell:

```powershell
$sources = Get-ChildItem -File *.java, email\*.java | ForEach-Object FullName
javac -cp ".;sqlite-jdbc.jar" $sources
```

Set the required API token and email provider settings, then run the server:

```powershell
$env:BLOODLINK_API_TOKEN = "replace-with-a-long-local-token"
$env:BREVO_API_KEY = "your-Brevo-API-key"
$env:BREVO_SENDER_EMAIL = "verified-sender@example.com"
$env:BLOODLINK_BASE_URL = "https://your-site.example/requester.html"
java -cp ".;sqlite-jdbc.jar" ApiServer
```

The API initializes/migrates the SQLite schema on startup. It uses Brevo's
transactional email endpoint by default; `BREVO_API_URL` can override that
endpoint for local testing. Keep the token and provider key on the server,
never in browser JavaScript.

### Endpoints

All write endpoints require `Authorization: Bearer <BLOODLINK_API_TOKEN>` and
JSON request bodies:

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/donors` | Register a donor (`full_name`, `age`, `blood_group`, `weight_kg`, `city`, `area`, `phone`, `email`, optional `last_donation`, `available`, `email_notifications`) |
| `PUT` | `/api/donors/{id}/availability` | Set `available` to `true` or `false` |
| `PATCH` | `/api/donors/{id}/verification` | Admin-verify with `verified`; verified donors can receive request alerts |
| `PATCH` | `/api/donors/{id}/email-notifications` | Set the donor's `email_notifications` flag |
| `POST` | `/api/requests` | Create a request (`requester_name`, `requester_email`, `blood_group`, `units_needed`, `hospital`, `city`, `area`, `urgency`, `contact_phone`, optional `email_notifications`) |
| `POST` | `/api/requests/{id}/accept` | Accept with a JSON `donor_id` |
| `PATCH` | `/api/requests/{id}/email-notifications` | Set the requester's `email_notifications` flag |
| `GET` | `/health` | Check API availability |

Donor alerts match eligible, verified donors by compatible blood group, city,
area priority, availability, 90-day cooldown, and notification preference.
When no eligible donor is in the request city, matching widens to other cities.
Email sending is queued off the request path, de-duplicated in `email_log`,
retried up to three attempts, and rate-limited to three request alerts per donor
per hour.

### Test without real email

In one PowerShell window, start the included fake inbox:

```powershell
java -cp ".;sqlite-jdbc.jar" FakeEmailInbox
```

In another window, point the API email service at it and start the backend:

```powershell
$env:BLOODLINK_API_TOKEN = "local-test-token"
$env:BREVO_API_KEY = "fake-local-key"
$env:BREVO_SENDER_EMAIL = "bloodlink@example.test"
$env:BREVO_API_URL = "http://127.0.0.1:8025/v3/smtp/email"
java -cp ".;sqlite-jdbc.jar" ApiServer
```

Use the API endpoints with that token. The fake inbox captures email payloads
locally. For a request-alert smoke test, create and verify a donor, then post a
compatible request in the same city:

```powershell
$headers = @{ Authorization = "Bearer local-test-token" }
$donorBody = @{
  full_name = "Test Donor"; age = 30; blood_group = "O+"; weight_kg = 65
  city = "Test City"; area = "Central"; phone = "+15555550101"
  email = "donor@example.test"; available = $true
} | ConvertTo-Json -Compress
$donor = Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8080/api/donors" `
  -Headers $headers -ContentType "application/json" -Body $donorBody
Invoke-RestMethod -Method Patch `
  -Uri "http://127.0.0.1:8080/api/donors/$($donor.id)/verification" `
  -Headers $headers -ContentType "application/json" -Body '{"verified":true}'
$requestBody = @{
  requester_name = "Test Requester"; requester_email = "requester@example.test"
  blood_group = "A+"; units_needed = 1; hospital = "Community Hospital"
  city = "Test City"; area = "Central"; urgency = "urgent"
  contact_phone = "+15555550102"
} | ConvertTo-Json -Compress
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8080/api/requests" `
  -Headers $headers -ContentType "application/json" -Body $requestBody
Invoke-RestMethod "http://127.0.0.1:8025/messages"
```

Inspect the captured request-alert payload; acceptance and availability can be
tested through their documented endpoints using the returned IDs. No real email
is sent by `FakeEmailInbox`.
The existing automated email tests run with:

```powershell
java -cp ".;sqlite-jdbc.jar" EmailServiceTest
```

For an existing database, `ApiServer` adds any missing email-related columns
and creates `email_log` automatically at startup. `migration.sql` is provided
for manual one-time migrations in a SQLite client; do not run its `ALTER TABLE`
statements again on a database already migrated.
