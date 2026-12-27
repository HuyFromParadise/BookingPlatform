# BookSpace Backend — 14-Day Fresher Build Plan

A day-by-day guide designed for a **fresher developer** starting from where your project is right now (`common`, `auth`, `user`, `role`, `location`, `resource`, `availability` + `V1`–`V6` already done).

> **Pace:** ~3–4 focused hours per day. Don't skip the **"Done when"** check at the end of each day — testing small beats debugging everything on Day 14.

---

## Week 1 — Booking Core, Holds & Approvals

### Day 1 — Local Infrastructure & Safety Net
- **Goal:** Run everything cleanly with one command and stop hardcoding secrets.
- **Tasks:**
  1. Create `docker-compose.yml` at repo root with `postgres`, `redis`, and `rabbitmq`.
  2. Add `.env.example` and move DB password / JWT secret to env vars in `application.yml`.
  3. Run `docker compose up -d` and start Spring Boot — verify Swagger loads and `V1`–`V6` run cleanly.
  4. Commit your working baseline to Git.
- **Learn:** Docker Compose basics, environment variables vs committed secrets.
- **Done when:** App starts cleanly against Docker Postgres + Redis + RabbitMQ, and `GET /api/resources` works in Swagger.

### Day 2 — Finish Small Gaps in `availability` & `resource`
- **Goal:** Close the remaining small holes before building bookings.
- **Tasks:**
  1. Update `AvailabilityService.findUnavailableResourceIds()` to also check `resource_operating_hours`.
  2. Add `PUT` / `DELETE` endpoints for `ResourceCategoryController` and `FacilityController` (block delete if referenced by a resource).
  3. Add a simple unit test class `ResourcePolicyTest` (test valid/invalid capacity, negative price, currency, min/max duration, `snapshotPrice`).
- **Learn:** How to write clean JUnit 5 + Mockito unit tests without starting Spring Boot.
- **Done when:** `.\mvnw.cmd test` passes your first real unit tests.

### Day 3 — Booking Database Table & GiST Constraint
- **Goal:** Design the booking schema so PostgreSQL itself blocks double bookings.
- **Tasks:**
  1. Create `V7__create_bookings.sql` with:
     - `CREATE EXTENSION IF NOT EXISTS btree_gist;`
     - `bookings` table (include `unit_price_snapshot`, `total_amount`, `currency`, `status`, `idempotency_key UNIQUE`, `version BIGINT`, `booking_period tstzrange`).
     - `EXCLUDE USING gist (resource_id WITH =, booking_period WITH &&)` for active statuses.
     - `booking_status_histories` (append-only table).
  2. Create `BookingStatus` enum, `Booking` entity, `BookingStatusHistory` entity, and repositories under `com.platform.booking`.
- **Learn:** Half-open range `[start, end)` (why `09:00–10:00` and `10:00–11:00` don't overlap) and PostgreSQL GiST exclusion constraints.
- **Done when:** Flyway applies `V7` cleanly; manually inserting two overlapping `CONFIRMED` rows in pgAdmin/DBeaver fails with an exclusion constraint error.

### Day 4 — Booking State Machine & Create API
- **Goal:** Implement `POST /api/bookings` cleanly with proper validation and conflict handling.
- **Tasks:**
  1. Create `BookingStateMachine` (simple `Map<BookingStatus, Set<BookingStatus>>` defining legal transitions).
  2. Implement `BookingService.create()` inside `@Transactional`:
     - Validate resource + availability (`AvailabilityValidationService.validate()`).
     - Calculate price with `ResourcePolicy.snapshotPrice()`.
     - Handle `Idempotency-Key` header (return existing booking if key already used).
     - Catch `DataIntegrityViolationException` (SQLState `23P01`) → throw `BusinessException(ErrorCode.BOOKING_TIME_CONFLICT)`.
     - Save initial `booking_status_histories` row.
  3. Build `BookingController`: `POST /api/bookings`, `GET /api/bookings/my`, `GET /api/bookings/{id}` (check ownership!).
- **Learn:** `@Transactional`, optimistic locking (`@Version`), idempotency keys, translating DB errors to HTTP `409 Conflict`.
- **Done when:** In Swagger, you can create a booking, retry with the same `Idempotency-Key` (no duplicate created), and overlapping request returns `409`.

### Day 5 — Cancel Booking & Connect Existing Ports
- **Goal:** Finish the booking lifecycle and wire it back into `availability` & `resource`.
- **Tasks:**
  1. Implement `POST /api/bookings/{id}/cancel`:
     - Verify caller is owner or manager/admin for that location.
     - Check allowed transition via `BookingStateMachine`.
     - Save status history row with reason.
  2. Implement `BookingConflictPort` (from `availability`) so availability search sees active bookings.
  3. Implement `ResourceBookingHistoryPort` (from `resource`) — both `existsBookingHistoryForResource()` and `hasActiveBookingsForResource()`.
- **Learn:** Ports/interfaces pattern (decoupling modules without circular dependencies).
- **Done when:** Deleting a resource with booking history returns `409`, and checking availability for a booked slot returns unavailable.

### Day 6 — Temporary Holds (DB + Redis)
- **Goal:** Let a user "lock" a slot for 10 minutes while paying.
- **Tasks:**
  1. Create `V8__create_booking_holds.sql` (`booking_holds` table with `expires_at` and `status`: `ACTIVE`, `CONVERTED`, `RELEASED`, `EXPIRED`).
  2. Create `BookingHold` entity, repository, and `HoldConflictPort` implementation.
  3. Add Redis helper to store active hold keys with TTL (`app.hold.ttl-minutes=10`).
  4. Add `POST /api/bookings/holds` and `DELETE /api/bookings/holds/{id}`.
  5. Update `POST /api/bookings` to accept an optional `holdId` (verify owner + unexpired + matching resource/time, then mark hold `CONVERTED`).
- **Learn:** Why Redis TTL alone isn't enough for *overlapping* time ranges, and why PostgreSQL stays the source of truth.
- **Done when:** User A creates a hold → User B gets `409` for the same/overlapping slot → User A releases or converts it.

### Day 7 — Expiration Scheduler + Week 1 Review
- **Goal:** Automatically free unpaid holds and `PENDING_PAYMENT` bookings.
- **Tasks:**
  1. Enable `@EnableScheduling` and write `HoldExpirationScheduler` running every 60 seconds.
  2. Mark expired holds as `EXPIRED` and expired `PENDING_PAYMENT` bookings as `EXPIRED` using conditional `UPDATE` / `FOR UPDATE SKIP LOCKED`.
  3. Delete expired Redis keys safely.
  4. **Week 1 Review:** Test full flow in Swagger: create hold → expire/cancel → re-book same slot. Refactor any messy code.
- **Learn:** Idempotent scheduled jobs (running it twice in a row must be safe).
- **Done when:** Setting `expires_at` to the past lets the scheduler expire it within 1 minute and frees the slot for a new booking.

---

## Week 2 — Approvals, Payments, Async Events & Interview Proof

### Day 8 — Manager Approval Workflow
- **Goal:** Support bookings where `approvalRequired = true`.
- **Tasks:**
  1. Create `V9__create_booking_approvals.sql` (`booking_approvals` table).
  2. Update `BookingService.create()`: if `resource.getApprovalRequired()` is `true`, set initial status to `PENDING_APPROVAL`; else `PENDING_PAYMENT`.
  3. Build `ApprovalController` (use `ManagerLocationGuard`!):
     - `GET /api/manager/bookings` (paginated, filter by status/location)
     - `PATCH /api/manager/bookings/{id}/approve` → `PENDING_PAYMENT` (or `CONFIRMED` if total is `0.00`)
     - `PATCH /api/manager/bookings/{id}/reject` → `REJECTED`
- **Learn:** Combining role-based (`@PreAuthorize`) and scope-based (`ManagerLocationGuard`) authorization.
- **Done when:** Manager A can approve Location A bookings, and gets `403 Forbidden` when trying Location B.

### Day 9 — Payment Initiation (Sandbox Gateway)
- **Goal:** Start a payment cleanly without coupling to one provider.
- **Tasks:**
  1. Create `V10__create_payments_and_refunds.sql`: `payments`, `payment_transactions` (`provider_event_id UNIQUE`), `refunds`.
  2. Create `PaymentGateway` interface + `SandboxPaymentGateway` implementation.
  3. Build `POST /api/payments` (owner only, booking must be `PENDING_PAYMENT`, requires `Idempotency-Key`, returns mock checkout URL + `paymentId`).
  4. Build `GET /api/bookings/{id}/payments`.
- **Learn:** Strategy pattern (`PaymentGateway` interface) and separating **payment state** from **booking state**.
- **Done when:** Creating a payment for a `PENDING_PAYMENT` booking works and retrying with the same `Idempotency-Key` returns the same payment.

### Day 10 — Payment Webhook & Idempotency
- **Goal:** Safely confirm bookings from signed webhooks (classic interview question!).
- **Tasks:**
  1. Create `WebhookSignatureVerifier` using HMAC-SHA256 (`javax.crypto.Mac`) with a secret from env.
  2. Build `POST /api/payments/webhook` (public in `SecurityConfig`, verified by HMAC header):
     - Reject invalid signature with `401`.
     - Check/insert `provider_event_id` (unique constraint) — if duplicate, return `200 OK` without changing state again.
     - In one `@Transactional` method: mark `payment` `SUCCEEDED`, transition `booking` → `CONFIRMED`, write `booking_status_histories`.
  3. Add a simple unit test for `WebhookSignatureVerifier`.
- **Learn:** Why you never trust payment status from the frontend, HMAC signatures, and webhook idempotency.
- **Done when:** Sending the same valid webhook twice updates the booking **once** and returns `200 OK` both times.

### Day 11 — Transactional Outbox & RabbitMQ Notifications
- **Goal:** Send booking/payment emails reliably without losing events.
- **Tasks:**
  1. Create `V11__create_outbox_and_notifications.sql` (`outbox_events` and `notifications` with `event_id UNIQUE`).
  2. Save an `outbox_events` row in the **same transaction** as `BookingConfirmed` / `BookingCancelled` / `BookingRejected`.
  3. Write a simple `@Scheduled` `OutboxPublisher` reading `PENDING` rows (`FOR UPDATE SKIP LOCKED`) and publishing to RabbitMQ (with a Dead-Letter Queue).
  4. Write a `@RabbitListener` consumer that saves a `notifications` row (skip if `event_id` already exists) and logs the email message.
- **Learn:** The dual-write problem and why Transactional Outbox + idempotent consumer solves it.
- **Done when:** Confirming a booking via webhook creates an `outbox_events` row, publishes it to RabbitMQ, and creates exactly one `notifications` row.

### Day 12 — Check-in/out, Reviews & Audit Logs
- **Goal:** Complete the real-world operations flow.
- **Tasks:**
  1. Create `V12__create_operations_tables.sql` (`check_ins`, `reviews`, `audit_logs`).
  2. Build `POST /api/staff/bookings/{id}/check-in` (`CONFIRMED` → `CHECKED_IN`) and `.../check-out` (`CHECKED_IN` → `COMPLETED`) with location scoping.
  3. Build `POST /api/bookings/{id}/review` (owner only, booking must be `COMPLETED`, one review per booking).
  4. Add an `AuditLogService` and call it on approve, reject, cancel, refund, and resource status changes.
- **Learn:** Audit trails for sensitive actions and enforcing business rules by state (`COMPLETED` before review).
- **Done when:** Full end-to-end flow works: hold → book → pay webhook → check-in → check-out → review, with audit entries recorded.

### Day 13 — Automated Tests (Including Concurrency!)
- **Goal:** Prove your system actually works under real pressure.
- **Tasks:**
  1. Set up a base `AbstractIntegrationTest` using Testcontainers PostgreSQL.
  2. Write integration tests for:
     - Overlapping booking rejected (`409`).
     - Back-to-back booking (`09:00–10:00` and `10:00–11:00`) allowed.
     - Duplicate webhook processed exactly once.
     - Manager A cannot manage Location B (`403`).
     - Expiration scheduler is idempotent.
  3. Write **the star interview test**: `BookingConcurrencyTest` using `ExecutorService` + `CountDownLatch` with 50–100 simultaneous requests for the same slot → assert `1` success and `N - 1` conflicts (`409`).
- **Learn:** Testcontainers, multi-threaded testing with `CountDownLatch`.
- **Done when:** `.\mvnw.cmd test` passes green, including the concurrency test!

### Day 14 — Polish, Metrics & Interview README
- **Goal:** Make the repo look like a strong hire's portfolio project.
- **Tasks:**
  1. Verify Actuator `/actuator/health` shows DB, Redis, and RabbitMQ as `UP`.
  2. Add clean `README.md` containing:
     - Project overview & 1-command setup (`docker compose up -d`).
     - Architecture diagram & Booking state diagram (Mermaid renders right on GitHub!).
     - "Key Engineering Decisions" section (3 short bullets: GiST constraint, Redis+DB holds, Webhook idempotency + Outbox).
     - Exact command to run the concurrency test + sample output.
  3. Practice explaining those 3 decisions out loud in under 2 minutes each.
- **Done when:** Someone opening your GitHub repo can run it, read the architecture in 3 minutes, and immediately see you understand real backend problems.

---

## Daily Habit (Saves Huge Time as a Fresher)
1. **Morning:** Write the migration (`V#`) → Entity → Repository → Service → Controller.
2. **Test immediately in Swagger** after each endpoint.
3. **One clean Git commit per day** (e.g., `feat(booking): add V7 schema with GiST exclusion constraint`).
4. **If stuck > 30 min:** Check the exact error log + ask for help on just that piece instead of rewriting whole files.
