# Futsal Hub

A booking hub for 4 futsal fields. Registered teams can either book a field
privately (opponent already arranged) or post an **Open Challenge** that other
teams can request to join — the host accepts one request and the match is
confirmed, with every other pending request auto-declined.

Stack: **Spring Boot 3 / Java 17** · **MySQL** · **Bootstrap 5** (static HTML/JS, no build step).

## 1. Prerequisites

- Java 17+
- Maven 3.9+ (or use the wrapper if you add one)
- MySQL 8 running locally

## 2. Configure the database

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.username=root
spring.datasource.password=your_mysql_password
```

The app auto-creates the `futsal_hub` database and tables on first run
(`spring.jpa.hibernate.ddl-auto=update`), and seeds 4 fields via `data.sql`.
`db/schema_reference.sql` is a plain-SQL copy of the same schema if you'd
rather set the tables up by hand.

## 3. Run it

```bash
mvn spring-boot:run
```

Then open **http://localhost:8080** — the Bootstrap frontend is served
directly from `src/main/resources/static/`.

## 4. How the demo flow works

1. Register two or more teams (different browser tabs/profiles, or just
   note down the team IDs shown after login).
2. Team A clicks **Book a field**, picks a field/time, and chooses
   **Open Challenge**.
3. Team B sees it under "Open challenges" and clicks **Request to play**.
4. Team A opens **View requests** on that booking and clicks **Accept**.
   The booking flips to `CONFIRMED` with Team B as the opponent; if any
   other team had also requested, their requests auto-flip to `DECLINED`.
5. For a match already arranged outside the app, use **Private** mode and
   enter the opponent's team ID directly — it's confirmed immediately, no
   request/accept step.

## 5. Auth model (read this before extending)

To keep the project focused on the booking domain, auth is intentionally
simple: `POST /api/teams/login` just verifies the password (BCrypt) and
returns the team's id/name. The frontend stores that in `localStorage` and
sends it back as an `X-Team-Id` header on every request; controllers read it
with `@RequestHeader("X-Team-Id")`. There's no session or token, so anyone
who knows a team's ID can act as that team — fine for coursework, **not**
fine for production. To harden it, swap this header for Spring Security +
JWT (or server sessions) and derive the acting team from the authenticated
principal instead of a client-supplied header.

## 6. Key design points worth calling out in a writeup

- **State machine**: `Booking.status` is `PENDING → CONFIRMED / CANCELLED`.
  Private bookings skip straight to `CONFIRMED` (`Booking#onCreate`).
  Open challenges stay `PENDING` until `BookingService.acceptChallengeRequest`
  confirms them.
- **The core invariant** — "accept one, decline the rest" — lives in
  `BookingService.acceptChallengeRequest`, wrapped in `@Transactional`, so
  it can't partially apply.
- **Concurrency safety**: `Booking` has a JPA `@Version` column, so two
  simultaneous "accept" calls on the same challenge can't both succeed —
  the second gets an `ObjectOptimisticLockingFailureException`, which the
  service translates into a friendly 400. A DB-level `UNIQUE(field_id,
  start_time, end_time)` constraint on `bookings` is the second line of
  defense against double-booking a slot.
- **Layering**: controller → service → repository, DTOs (Java records) at
  the boundary so entities never leak into JSON responses directly.

## 7. Project layout

```
src/main/java/com/futsalhub/
  entity/      Team, Field, Booking, ChallengeRequest + enums
  repository/  Spring Data JPA interfaces
  service/     TeamService, FieldService, BookingService (business rules live here)
  controller/  REST endpoints
  dto/         request/response records
  exception/   custom exceptions + @RestControllerAdvice handler
src/main/resources/
  application.properties, data.sql
  static/      index.html, css/style.css, js/app.js  (Bootstrap frontend)
db/schema_reference.sql
```
