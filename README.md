# EventSphere — Enterprise-Grade Event Ticket Booking Platform

**Tagline:** *Discover. Reserve. Experience.*

EventSphere is a full-stack, production-style Event Discovery & Ticket Reservation Platform built with **Java 25**, **Spring Boot 3.5**, **PostgreSQL**, **Redis**, and **React + TypeScript + Tailwind CSS**.

---

## Key Features

- **Authentication & Session Security**
  - Short-lived JWT access tokens + rotating `HttpOnly` refresh tokens with reuse detection & family revocation.
  - 15-minute inactivity timeout (with 2-minute warning), 8-hour absolute session expiration, and atomic Redis-backed **500-request-per-session** limit.
  - Multi-device active session management, account lockout after failed attempts, email verification, and password reset.
- **Role-Based Access Control (RBAC)**
  - `CUSTOMER`, `EVENT_MANAGER` (with ownership enforcement), and `SUPER_ADMIN`.
- **IRCTC-Inspired Seat Locking**
  - 5-minute Redis `SETNX` distributed seat locking + PostgreSQL `PESSIMISTIC_WRITE` (`FOR UPDATE`) as the source of truth.
  - Automatic scheduled expiration cleanup and manual release/extension.
- **Bookings, Simulated Payments & E-Tickets**
  - Booking creation, simulated payment gateway (`INITIATED`, `SUCCESS`, `FAILED`, `REFUNDED`), cancellation with inventory restoration & audit logging, and downloadable **PDF E-Tickets with QR codes** + organizer QR check-in.
- **Discovery, Analytics & Multilingual UI**
  - Debounced search, category/city/price filters, pagination, Recharts analytics dashboards, dark/light themes, and **i18next** support for **English, Hindi, and Punjabi**.

---

## Local Setup & Running

### Prerequisites
- **Java 25** & **Maven 3.9+**
- **Node.js 20+** & **npm**
- **Docker Desktop**

### 1. Start PostgreSQL & Redis
```bash
cp .env.example .env
docker compose up -d
```
*(Docker PostgreSQL is mapped to port `5433` to avoid conflicts with any local PostgreSQL on `5432`, and Redis is on `6379`.)*

### 2. Run the Backend
```bash
cd backend
mvn spring-boot:run
```
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Flyway automatically runs `V1__init_schema.sql`, `V2__seed_data.sql`, and `V3__seed_seats.sql` on startup.

### 3. Run the Frontend
```bash
cd frontend
npm install
npm run dev
```
- Frontend App: `http://localhost:5173`

### Seeded Accounts (Password: `password`)
- **Super Admin:** `admin@eventsphere.in`
- **Event Manager:** `manager@eventsphere.in`
- **Customer:** `customer@eventsphere.in`

---

## Test Report

### Backend Unit Tests (`mvn test`)
- **`AuthServiceTest`**: 3/3 passed (registration email normalization & BCrypt hashing, duplicate email rejection, refresh token reuse detection & family revocation).
- **`BookingServiceTest`**: 2/2 passed (booking cancellation inventory restoration, duplicate cancellation prevention).
- **Total**: **5/5 tests passed, 0 failures, 0 errors**.

### Frontend Build (`npm run build`)
- `tsc -b && vite build` passed with **0 TypeScript errors**, producing `dist/index.html`, CSS, and JS bundles.

---

## Screenshots

> Add screenshots of the running application here (Landing Page, Event Discovery, Interactive Seat Map & Countdown, Customer Dashboard, Admin Analytics).

---

## My AI Usage

I used **Google Antigravity** (AI coding assistant) as an engineering pair-programmer throughout this assessment:
- **Architecture & Database Design**: Used AI to scaffold the normalized PostgreSQL Flyway migrations (`V1`–`V3`), layered Spring Boot package structure, and Docker Compose setup.
- **Security & Concurrency Implementation**: Collaborated with AI to implement JWT + rotating refresh token reuse detection, Redis atomic request-limit tracking, and Redis + PostgreSQL pessimistic seat-locking workflows.
- **Frontend & i18n**: Used AI to scaffold the React + TypeScript + Tailwind CSS pages, TanStack Query hooks, Recharts analytics, and English/Hindi/Punjabi `i18next` translations.
- **Verification**: All generated code was compiled, tested (`mvn test`, `npm run build`), and verified against a live PostgreSQL + Redis Docker environment.

The complete, unedited AI session history is included in [`prompts/`](./prompts/).
