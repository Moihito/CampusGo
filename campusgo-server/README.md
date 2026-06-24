# CampusGo Server

CampusGo Server is the Spring Boot backend for the CampusGo campus activity registration and smart check-in platform.

## Tech Stack

- Java 17
- Spring Boot 3.3.x
- Maven Wrapper
- Spring Web
- Spring Validation
- Spring Security
- MySQL Driver
- MyBatis-Plus
- JJWT 0.12.x
- ZXing
- Lombok

## Project Structure

```text
src/main/java/com/campusgo
|-- common
|-- config
|-- controller
|-- dto
|-- entity
|-- exception
|-- mapper
|-- security
|-- service
|   `-- impl
|-- utils
`-- vo
```

## Response Format

All normal API responses use `ApiResponse<T>`:

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

Error responses keep the same shape:

```json
{
  "code": 400,
  "message": "请求参数错误",
  "data": null
}
```

Unknown server exceptions are logged with the full stack trace and return only a generic message to clients.

## Configuration

The default active profile is `dev`. Local database and JWT settings can be provided through environment variables or `src/main/resources/application-dev.yml`.

| Environment variable | Default value |
| --- | --- |
| `CAMPUSGO_DB_HOST` | `localhost` |
| `CAMPUSGO_DB_PORT` | `3306` |
| `CAMPUSGO_DB_NAME` | `campusgo` |
| `CAMPUSGO_DB_USERNAME` | `root` |
| `CAMPUSGO_DB_PASSWORD` | empty |
| `JWT_SECRET` | empty, must be configured |
| `JWT_EXPIRATION` | `7200000` |
| `CHECKIN_EARLY_MINUTES` | `60` |
| `CHECKIN_LATE_MINUTES` | `30` |

`JWT_SECRET` must be non-empty and at least 32 characters. The application fails fast at startup when it is missing or too short.

Example PowerShell configuration:

```powershell
$env:CAMPUSGO_DB_USERNAME = "root"
$env:CAMPUSGO_DB_PASSWORD = "your_password"
$env:JWT_SECRET = "replace-with-a-long-random-local-secret"
```

`application-dev.yml` is ignored by Git so local credentials are not committed. Use `src/main/resources/application-dev.yml.example` as a template; do not put real secrets into the example file.

## Database

Create and seed the local database with:

```powershell
mysql -u root -p < D:\CampusGo\sql\01_init.sql
```

Import repeatable demo activities for local frontend demos:

```powershell
mysql -u root -p campusgo < D:\CampusGo\sql\02_demo_data.sql
```

The local demo administrator account is:

```text
username: admin
password: 123456
```

This account is only for local demonstration. Production deployments must replace the administrator password.

## Run

Make sure JDK 17 or newer is installed.

```powershell
.\mvnw.cmd spring-boot:run
```

The default port is `8080`.

## Health Checks

Server health:

```powershell
curl http://localhost:8080/api/health
```

Expected response:

```json
{
  "code": 200,
  "message": "success",
  "data": "CampusGo server is running"
}
```

Database health:

```powershell
curl http://localhost:8080/api/health/database
```

Expected success response:

```json
{
  "code": 200,
  "message": "success",
  "data": "Database connection is healthy"
}
```

## Activity Categories

List enabled activity categories:

```powershell
curl http://localhost:8080/api/categories
```

This public endpoint returns only categories with `status = 1`, ordered by `sortOrder` ascending and then `id` ascending.

## Authentication APIs

Register a student:

```powershell
curl -X POST http://localhost:8080/api/auth/register `
  -H "Content-Type: application/json" `
  -d "{\"username\":\"student001\",\"password\":\"123456\",\"realName\":\"Student One\",\"studentNo\":\"S001\",\"email\":\"student001@example.com\",\"phone\":\"13800138000\"}"
```

Login:

```powershell
curl -X POST http://localhost:8080/api/auth/login `
  -H "Content-Type: application/json" `
  -d "{\"username\":\"student001\",\"password\":\"123456\"}"
```

Access the current user endpoint with the returned JWT:

```powershell
curl http://localhost:8080/api/auth/me `
  -H "Authorization: Bearer <token>"
```

Public endpoints:

- `GET /api/health/**`
- `GET /api/categories/**`
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/activities`
- `GET /api/activities/{id}`

Other `/api/**` endpoints require `Authorization: Bearer <token>`.

## Activity Workflow APIs

List published activities. This endpoint is public and supports `keyword`, `categoryId`, `pageNum`, and `pageSize`.

```powershell
curl "http://localhost:8080/api/activities?keyword=Campus&categoryId=1&pageNum=1&pageSize=10"
```

Save an activity draft. The current user must have `ORGANIZER` or `ADMIN`.

```powershell
curl -X POST http://localhost:8080/api/activities/drafts `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"title\":\"Campus Talk\",\"summary\":\"Short intro\",\"content\":\"Full detail\",\"categoryId\":1,\"organizerName\":\"Student Union\",\"location\":\"Main Hall\",\"registrationStartTime\":\"2030-01-01T09:00:00\",\"registrationEndTime\":\"2030-01-02T09:00:00\",\"activityStartTime\":\"2030-01-03T09:00:00\",\"activityEndTime\":\"2030-01-03T11:00:00\",\"maxParticipants\":100}"
```

Edit a draft or rejected activity. Organizers can edit only their own activities; administrators can edit any activity.

```powershell
curl -X PUT http://localhost:8080/api/activities/1 `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"title\":\"Campus Talk Updated\",\"summary\":\"Short intro\",\"content\":\"Full detail\",\"categoryId\":1,\"organizerName\":\"Student Union\",\"location\":\"Main Hall\",\"registrationStartTime\":\"2030-01-01T09:00:00\",\"registrationEndTime\":\"2030-01-02T09:00:00\",\"activityStartTime\":\"2030-01-03T09:00:00\",\"activityEndTime\":\"2030-01-03T11:00:00\",\"maxParticipants\":100}"
```

Submit a draft for review. The current user must be the activity owner or `ADMIN`.

```powershell
curl -X POST http://localhost:8080/api/activities/1/submit `
  -H "Authorization: Bearer <token>"
```

Approve an activity. The current user must have `ADMIN`.

```powershell
curl -X POST http://localhost:8080/api/admin/activities/1/approve `
  -H "Authorization: Bearer <admin-token>" `
  -H "Content-Type: application/json" `
  -d "{\"auditRemark\":\"approved\"}"
```

Use the unified audit endpoint to approve or reject. Rejection requires a remark.

```powershell
curl -X POST http://localhost:8080/api/admin/activities/1/audit `
  -H "Authorization: Bearer <admin-token>" `
  -H "Content-Type: application/json" `
  -d "{\"approved\":false,\"remark\":\"Need more details\"}"
```

List my activities. Organizers see only their own activities; administrators see all activities.

```powershell
curl "http://localhost:8080/api/activities/my?status=0&pageNum=1&pageSize=10" `
  -H "Authorization: Bearer <token>"
```

Read my activity management detail:

```powershell
curl http://localhost:8080/api/activities/my/1 `
  -H "Authorization: Bearer <token>"
```

Read a published activity detail. This endpoint is public, but only published activities are visible.

```powershell
curl http://localhost:8080/api/activities/1
```

Activity status values currently used by this workflow:

- `0`: draft
- `1`: pending review
- `2`: published
- `7`: rejected

## Registration APIs

Registration status values:

- `0`: cancelled
- `1`: registered
- `2`: waitlisted, reserved for a later phase
- `3`: invalid, reserved for a later phase

Register for a published activity:

```powershell
curl -X POST http://localhost:8080/api/activities/1/registrations `
  -H "Authorization: Bearer <token>"
```

Example response, shortened and with token-like values masked:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "registrationNo": "CG20300101120000****",
    "qrCodeUrl": "/api/registrations/1/qrcode",
    "registrationStatus": 1,
    "registrationStatusText": "报名成功",
    "activityId": 1,
    "activityTitle": "Campus Talk",
    "canCancel": true,
    "canShowQrCode": true
  }
}
```

The raw QR credential is not returned by normal JSON APIs. The backend stores a random `qrToken` and renders it dynamically as a PNG only for the current student's own active registration.

Cancel a registration:

```powershell
curl -X POST http://localhost:8080/api/registrations/1/cancel `
  -H "Authorization: Bearer <token>" `
  -H "Content-Type: application/json" `
  -d "{\"reason\":\"Schedule conflict\"}"
```

List my registrations:

```powershell
curl "http://localhost:8080/api/registrations/my?status=1&keyword=Campus&pageNum=1&pageSize=10" `
  -H "Authorization: Bearer <token>"
```

Read my registration detail:

```powershell
curl http://localhost:8080/api/registrations/1 `
  -H "Authorization: Bearer <token>"
```

Query my registration status for an activity:

```powershell
curl http://localhost:8080/api/activities/1/registration `
  -H "Authorization: Bearer <token>"
```

If the current user has never registered for the activity, this endpoint returns `data: null`.

Capacity is changed with atomic SQL updates instead of "select count, then update". Registration first validates activity status and time range, then executes:

```sql
UPDATE activity
SET registration_count = registration_count + 1
WHERE id = ?
  AND status = 2
  AND (max_participants = 0 OR registration_count < max_participants);
```

This prevents two concurrent requests from both seeing the same remaining slot. Cancellation returns capacity with a conditional decrement that never drops below zero. Re-registration after cancellation reuses the existing `activity_registration` row because the database has a unique `(activity_id, user_id)` constraint; the old row is restored to `REGISTERED` and receives a fresh `registrationNo` and `qrToken`.

To test a limited-capacity activity, create or seed a published activity with `max_participants = 1`, then send concurrent registration requests from two different users. `RegistrationIntegrationTest` uses `CountDownLatch` and `ExecutorService` to synchronize two requests and verifies that only one succeeds, `registration_count` remains `1`, and only one `REGISTERED` row exists.

## Check-in APIs

Check-in uses a server-generated QR image. The QR payload contains only an opaque random credential with the `CG1:` prefix; it does not contain personal information, activity details, phone numbers, emails, or database connection data.

Get my registration QR code PNG:

```powershell
curl http://localhost:8080/api/registrations/1/qrcode `
  -H "Authorization: Bearer <student-token>" `
  --output registration-1.png
```

Query my check-in status:

```powershell
curl http://localhost:8080/api/registrations/1/check-in-status `
  -H "Authorization: Bearer <student-token>"
```

Scan check-in. The current user must be the activity organizer or an administrator.

```powershell
curl -X POST http://localhost:8080/api/activities/1/check-ins/scan `
  -H "Authorization: Bearer <organizer-or-admin-token>" `
  -H "Content-Type: application/json" `
  -d "{\"qrContent\":\"CG1:<opaque-token-from-qr>\"}"
```

Manual check-in. The current user must be the activity organizer or an administrator.

```powershell
curl -X POST http://localhost:8080/api/activities/1/check-ins/manual `
  -H "Authorization: Bearer <organizer-or-admin-token>" `
  -H "Content-Type: application/json" `
  -d "{\"registrationId\":1,\"remark\":\"Student presented campus card\"}"
```

List check-in records for an activity:

```powershell
curl "http://localhost:8080/api/activities/1/check-ins?keyword=Alice&checkInType=1&pageNum=1&pageSize=10" `
  -H "Authorization: Bearer <organizer-or-admin-token>"
```

Rules enforced by the service:

- Students can fetch only their own QR code and own check-in status.
- Students cannot scan, manually check in, or list activity check-in records.
- Organizers can operate only activities they created; administrators can operate any activity.
- Only `PUBLISHED` and `IN_PROGRESS` activities can be checked in.
- Check-in is allowed from `activityStartTime - CHECKIN_EARLY_MINUTES` through `activityEndTime + CHECKIN_LATE_MINUTES`.
- Cancelled registrations cannot be checked in.
- A registration can be checked in only once. The `check_in_record.registration_id` unique key and a transaction prevent duplicate records and keep `activity.check_in_count` consistent.
- Invalid QR codes, QR codes from another activity, duplicate check-ins, and out-of-window check-ins return the unified error response format.

Example scan success response:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "registrationId": 1,
    "registrationNo": "CG20300101120000****",
    "attendeeName": "Alice",
    "studentNo": "S001",
    "checkInType": 1,
    "checkInTypeText": "扫码签到",
    "message": "签到成功"
  }
}
```

Example duplicate check-in response:

```json
{
  "code": 400,
  "message": "该报名记录已签到",
  "data": null
}
```

`CheckInIntegrationTest` covers QR image access control, organizer scan check-in, manual check-in, invalid QR rejection, cross-activity QR rejection, cancelled and out-of-window rejection, student/other-organizer authorization failures, personal check-in status scoping, organizer/admin record listing, and concurrent duplicate scan prevention.

## Statistics APIs

Read statistics for one activity. The current user must be the activity organizer or an administrator.

```powershell
curl http://localhost:8080/api/activities/1/statistics `
  -H "Authorization: Bearer <organizer-or-admin-token>"
```

Example response, shortened and without internal contact fields:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "activityId": 1,
    "activityTitle": "Campus Talk",
    "activityStatus": 2,
    "maxParticipants": 100,
    "registrationCount": 50,
    "checkInCount": 35,
    "remainingSlots": 50,
    "registrationRate": 50.00,
    "checkInRate": 70.00,
    "registeredCount": 50,
    "cancelledCount": 3,
    "waitlistedCount": 0,
    "invalidCount": 0,
    "scanCheckInCount": 30,
    "manualCheckInCount": 5,
    "recentCheckIns": [
      {
        "attendeeName": "Alice",
        "studentNo": "S001",
        "registrationNo": "CG20300101120000****",
        "checkInType": 1,
        "checkInTypeText": "扫码签到",
        "checkInTime": "2030-01-03T09:10:00"
      }
    ]
  }
}
```

Read administrator dashboard overview. The current user must have `ADMIN`.

```powershell
curl http://localhost:8080/api/admin/dashboard/overview `
  -H "Authorization: Bearer <admin-token>"
```

The statistics implementation uses aggregate SQL for counts and recent-record queries. Students receive `403`, organizers can read only their own activity statistics, and administrators can read all activity statistics plus the platform overview.

## Test

```powershell
.\mvnw.cmd test
```

Integration tests use the real local MySQL database. Authentication, activity, registration, check-in, and statistics tests use fixed test prefixes and clean their data before and after test execution.

## Notes

This phase implements student registration, username/password login, JWT authentication, current-user lookup, activity publishing workflow, registration/cancellation workflows, QR code image generation, scan check-in, manual check-in, check-in record queries, personal check-in status, duplicate check-in prevention, activity statistics, and administrator dashboard overview. Redis, waitlist activation, notifications, file upload, administrator user management, refresh tokens, and organizer applications are intentionally not implemented yet.
