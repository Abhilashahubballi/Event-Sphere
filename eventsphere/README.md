# EventSphere – Event Booking & Ticket Management

React 18 (Vite) · Spring Boot 3.3 (Java 17) · MySQL 8 · Flyway · JWT

## Features
- Sign up / sign in (attendee or organizer), BCrypt passwords, JWT, role-based access
- Public event search (text, city, category, pagination)
- Organizers: create events with multiple ticket tiers, publish, see sold / revenue / checked-in
- Booking: row-locked inventory (no overselling), idempotency keys (safe retries), payment gateway abstraction
- QR-code tickets, cancellations (up to 24h before, inventory restored + refund hook), door check-in (double-scan safe)

## Run locally (Docker)
```bash
cp .env.example .env        # edit the secrets
docker compose up --build   # app at http://localhost:8081
```

## Run for development
```bash
# MySQL: create db/user "eventsphere" (or: docker compose up db)
cd backend && JWT_SECRET=$(openssl rand -base64 48) mvn spring-boot:run
cd frontend && npm install && npm run dev      # http://localhost:5173 (proxies /api to :8080)
```
Tests: `cd backend && mvn verify`

## API summary
| Method | Path | Access |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | public (rate-limited) |
| GET | /api/events?q&city&category&page&size, /api/events/{id} | public |
| POST/PUT | /api/events, /api/events/{id} | organizer/admin (owner) |
| POST | /api/events/{id}/publish | owner |
| GET | /api/events/{id}/stats, /api/organizer/events | owner |
| POST | /api/bookings | signed in |
| GET | /api/bookings/mine, /api/tickets/{code}/qr | signed in (owner) |
| POST | /api/bookings/{id}/cancel | booking owner |
| POST | /api/checkin | organizer of that event |
| GET | /actuator/health | public |

## Before real launch (known gaps)
1. **Payments**: only `MockPaymentGateway` ships. Implement `PaymentGateway` for Stripe/Razorpay (server-side intents + webhooks).
2. **Email**: no confirmation/reminder emails yet (add Spring Mail / SES).
3. **Auth hardening**: add refresh tokens or httpOnly cookies, email verification, password reset, an admin bootstrap user.
4. **Integration tests**: only service unit tests exist; add Testcontainers (MySQL) tests for the booking concurrency path.
5. **Ops**: TLS termination, DB backups, centralized logs/metrics (Actuator + Prometheus), per-environment secrets, Redis-backed rate limiting if you run >1 API instance.
6. Event cancellation (with mass refunds) and waitlists are not implemented.
