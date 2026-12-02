# CareSlot: Doctor Appointment Booking System

Spring Boot 3 + Spring Security (JWT) + Spring Data JPA backend, React (Vite) frontend.

## Run it

**Real email delivery through Gmail**:

1. Enable 2-Step Verification on the Gmail account you will send from, then create an App Password in your Google Account security settings.
2. Set these values in the same PowerShell terminal used to start the backend:

```powershell
$env:MAIL_HOST = 'smtp.gmail.com'
$env:MAIL_PORT = '587'
$env:MAIL_USERNAME = 'your-sender@gmail.com'
$env:MAIL_PASSWORD = 'your-16-character-app-password'
$env:MAIL_FROM = 'your-sender@gmail.com'
$env:MAIL_SMTP_AUTH = 'true'
$env:MAIL_SMTP_STARTTLS = 'true'
```

Use the App Password, not your normal Gmail password. Keep it private and do not commit it. The address entered during signup remains the recipient; Gmail sends the verification code to that address. Revoke and replace any mail password that was previously stored in `application.properties`.

**Local email testing** (optional, Docker):

```powershell
# Run from the project root in a separate terminal.
docker compose up -d mailpit
```

Mailpit captures messages instead of delivering them to real inboxes. To use it,
set these values in the backend terminal instead of the Gmail settings above:

```powershell
$env:MAIL_HOST = 'localhost'
$env:MAIL_PORT = '1025'
$env:MAIL_USERNAME = ''
$env:MAIL_PASSWORD = ''
$env:MAIL_FROM = 'noreply@careslot.local'
$env:MAIL_SMTP_AUTH = 'false'
$env:MAIL_SMTP_STARTTLS = 'false'
```

Open <http://localhost:8025> to view captured registration codes.

**Backend** (Java 17+, Maven):

```powershell
cd backend
# Set the MySQL password in this terminal before starting the backend.
$env:DB_PASSWORD = '<mysql-password>'
mvn spring-boot:run          # http://localhost:8080
mvn test                     # concurrency + security/error tests
```

**Frontend** (Node 18+):

```powershell
cd frontend
npm install
npm run dev                  # http://localhost:5173
```

The backend uses MySQL at `localhost:3306/HospitalDB` and seeds demo data on first start. The `HospitalDB` database must exist before starting the backend. `DB_PASSWORD` is required. Gmail SMTP is the default; set the sender credentials above before starting the backend. You can use another SMTP provider by overriding the same `MAIL_*` variables. Never commit SMTP credentials.

Registration first sends a six-digit code to the supplied email. Submit it to `/api/auth/register/verify-otp` to create the account and receive a JWT; `/api/auth/register/resend-otp` can send another code after the 60-second cooldown.
Forgot-password requests send a reset code when the email belongs to an account. Codes expire after 10 minutes, can be requested again after 60 seconds, and are limited to five verification attempts. The response is intentionally the same for registered and unknown email addresses.

Set `JWT_SECRET` (32+ characters) and `CORS_ORIGIN` as environment variables outside local development.

| Role    | Login                       | Password     |
|---------|-----------------------------|--------------|
| Admin   | admin@clinic.com            | Admin@123    |
| Doctor  | asha.rao@clinic.com         | Doctor@123   |
| Patient | patient@demo.com            | Patient@123  |

## Roles and permissions

| Role    | Can do |
|---------|--------|
| Public  | Search doctors, view a doctor and their open slots, register as a patient, log in |
| PATIENT | Book a slot, list own appointments, cancel own appointments |
| DOCTOR  | Publish slots (single or a whole day), remove unbooked slots, see appointments booked with them |
| ADMIN   | Create doctor accounts, see all users and appointments, cancel any appointment, view stats |

Public sign-up only creates patients. Doctors are created by an admin, so nobody can self-assign a privileged role.

## API

| Method | Path | Role |
|--------|------|------|
| POST | `/api/auth/register`, `/api/auth/register/verify-otp`, `/api/auth/register/resend-otp`, `/api/auth/forgot-password`, `/api/auth/reset-password`, `/api/auth/login` | public |
| GET | `/api/auth/me` | any logged in |
| GET | `/api/doctors?specialty=&name=&page=&size=` | public |
| GET | `/api/doctors/specialties`, `/api/doctors/{id}`, `/api/doctors/{id}/slots?page=&size=` | public |
| POST | `/api/patient/appointments` `{slotId, reason}` | PATIENT |
| GET | `/api/patient/appointments?page=&size=` | PATIENT |
| PATCH | `/api/patient/appointments/{id}/cancel` | PATIENT |
| GET/POST | `/api/doctor/slots`, `/api/doctor/slots/bulk` | DOCTOR |
| DELETE | `/api/doctor/slots/{id}` | DOCTOR |
| GET | `/api/doctor/appointments` | DOCTOR |
| POST | `/api/admin/doctors` | ADMIN |
| GET | `/api/admin/users`, `/api/admin/appointments`, `/api/admin/stats` | ADMIN |
| PATCH | `/api/admin/appointments/{id}/cancel` | ADMIN |

Send the token as `Authorization: Bearer <jwt>`.

## Error format

Every error, including 401/403 produced by the security filters, has the same shape:

```json
{
  "timestamp": "2026-12-01T17:10:00",
  "status": 409,
  "error": "Conflict",
  "message": "Slot 12 is no longer available. Please pick another time.",
  "path": "/api/patient/appointments",
  "fieldErrors": { "email": "Email must be valid" }
}
```

`fieldErrors` appears only on validation failures (400).

## How double booking is prevented (interview talking points)

1. **`@Transactional`** on `BookingService.book` makes "check slot is free, mark booked, insert appointment" one atomic unit.
2. **Pessimistic row lock**: the slot is loaded with `SELECT ... FOR UPDATE` (`@Lock(PESSIMISTIC_WRITE)` in `TimeSlotRepository`). A second request for the same slot waits, then sees `BOOKED` and gets a `409`.
3. **Optimistic lock as a backstop**: `TimeSlot` has a `@Version` column; a stale write fails and the global handler returns `409` too.
4. **Database constraint**: unique `(doctor_id, start_time)` stops a doctor publishing the same slot twice; the service also rejects overlapping slots.
5. **Proof**: `BookingConcurrencyTest` fires 10 threads at one slot and asserts exactly one booking succeeds.

Cancelling takes the same lock, so a cancel and a new booking of the same slot cannot interleave.

## Other design notes

- **Search and pagination**: a JPQL query on `DoctorRepository` does case-insensitive partial matching on specialty and name, returning a `Page`. Page size is capped at 50 server side. Lists return a stable `PageResponse` envelope rather than Spring's internal `Page` JSON.
- **Security**: stateless JWT (HS256); a filter validates the token and reloads the user from the database on every request. Role rules live in `SecurityConfig`; ownership rules (a patient can only cancel their own appointment) live in the services.
- **Registration and password recovery**: new patient accounts are created only after the email OTP is verified. Password resets also require an email OTP. Codes expire after 10 minutes, can be requested again after 60 seconds, and allow at most five attempts.
- **DTOs everywhere**: entities never reach the API, so password hashes cannot leak.
- **Global exception handler**: `@RestControllerAdvice` for controller errors, plus a custom entry point and access-denied handler for errors raised in the security filters.

## Ideas to extend

- Email or SMS appointment reminders.
- Refresh tokens, and moving the JWT to an httpOnly cookie.
- Cancellation cut-off window (for example 2 hours before start).
- Doctor profile editing, ratings, Flyway migrations, Docker Compose, and a GitHub Actions pipeline running `mvn test`.
