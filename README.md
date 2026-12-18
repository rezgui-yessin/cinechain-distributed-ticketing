# 🎬 CineChain — Distributed Cinema Ticketing & Web3 Entertainment Platform

[![Frontend Deployment](https://img.shields.io/badge/Vercel-Deployed-brightgreen?logo=vercel)](https://frontend-three-inky-29.vercel.app)
[![Backend](https://img.shields.io/badge/Spring%20Boot-3.2.3-green?logo=springboot)](https://spring.io/projects/spring-boot)
[![Frontend](https://img.shields.io/badge/Angular-18-red?logo=angular)](https://angular.dev)
[![AI Integration](https://img.shields.io/badge/Google%20Gemini-1.5%20Flash-blue?logo=google)](https://ai.google.dev/)
[![Payments](https://img.shields.io/badge/Stripe-Payment%20Engine-635bff?logo=stripe)](https://stripe.com)
[![Storage](https://img.shields.io/badge/Cloudinary-CDN%20Storage-3448C5?logo=cloudinary)](https://cloudinary.com)
[![Test Suite](https://img.shields.io/badge/Tests-57%2F57%20Passed%20(100%25)-success)](./test_suite.js)

---

## 📖 What This Project Is About

**CineChain** is a full-stack cinema management, ticket booking, and Web3-inspired entertainment platform. It is designed to solve real-world ticketing problems—such as **double-booking under high concurrency**, **ticket fraud/scalping**, **slow cinema gate check-ins**, and **disconnected snack ordering**—by combining:

1. **Transactional Seat Locking & Real-Time Updates:** Prevents two customers from booking the same seat at the same time using PostgreSQL pessimistic row locks (`PESSIMISTIC_WRITE`) and broadcasts seat availability instantly to all connected browsers via STOMP WebSockets.
2. **Cryptographic QR Tickets & Audit Ledger:** Every ticket receives a signed JSON QR payload (generated with ZXing) and an immutable SHA-256 ledger entry (`BlockchainTransaction`) tracking its full lifecycle (`TICKET_ISSUED`, `TICKET_VALIDATED`, `TICKET_LISTED_RESALE`, `TICKET_RESOLD`, `TICKET_CANCELLED`, `TICKET_EXPIRED`).
3. **Anti-Scalping P2P Resale & Collectible NFT Stubs:** Ticket holders who cannot attend can resell tickets at or below face value. Once a ticket is scanned at the cinema, it can be claimed as a commemorative digital NFT stub (POAP).
4. **AI & Modern Cinema Experience:** Includes a Google Gemini-powered Movie Concierge chatbot, AI review moderation & sentiment analysis, Stripe payment processing, Cloudinary media uploads, and an in-seat food/drink ordering system wired to a live Kitchen Display System (KDS).

---

## 🌐 Live Production Links

* **Frontend (Vercel):** [https://frontend-three-inky-29.vercel.app](https://frontend-three-inky-29.vercel.app)
* **GitHub Repository:** [rezgui-yessin/cinechain-distributed-ticketing](https://github.com/rezgui-yessin/cinechain-distributed-ticketing)

---

## ⚙️ How It Works (Architecture & Data Flow)

```text
┌───────────────────────────┐        HTTP /api/*         ┌──────────────────────────────┐
│   Angular 18 Frontend     │ ─────────────────────────► │   Spring Boot 3.2.3 API      │
│   (Port 4200 / Vercel)    │                            │   (Port 8080, Java 21)       │
│                           │ ◄───────────────────────── │                              │
│  • AuthInterceptor (JWT)  │   STOMP /ws & /ws-native   │  • Spring Security (JWT)     │
│  • WebSocketService       │   (Real-time topics/queues)│  • JPA / Hibernate           │
└───────────────────────────┘                            └──────┬──────────┬────────────┘
                                                                │          │
                                                ┌───────────────▼──┐    ┌──▼────────────┐
                                                │  PostgreSQL 15   │    │   Redis 7     │
                                                │  (Port 5433)     │    │  (Port 6379)  │
                                                └──────────────────┘    └───────────────┘
                                                         │
                         External Integrations: Stripe • Google Gemini • Cloudinary
```

1. **Frontend → Backend Routing:** In local development, Angular's `proxy.conf.json` forwards `/api`, `/ws`, and `/ws-native` to `http://localhost:8080`. In Docker/production, Nginx (`nginx.conf`) or Vercel (`vercel.json`) handles routing and SPA rewrites.
2. **Authentication & Auto-Refresh:** Logging in returns a short-lived JWT `accessToken` and a `refreshToken`. The Angular `authInterceptor` attaches `Bearer <token>` to every request and automatically calls `/api/auth/refresh` on `401`/`403` responses before retrying failed requests.
3. **Database & JPA Joins:** Repositories use `@EntityGraph` and `JOIN FETCH` queries (`BookingRepository`, `TicketRepository`, `ResaleListingRepository`) to load related `Movie`, `Screening`, `Hall`, `Cinema`, `Seat`, and `Customer` entities without N+1 query issues.

---

## 🧩 All Project Functions & Modules

### 1. Authentication & User Management (`AuthController`, `UserController`)
* **Registration & Login:** Customer registration (`/register`), login (`/login`), token refresh (`/api/auth/refresh`), and logout (`/api/auth/logout`).
* **Role-Based Access Control:** Separate `ADMIN` and `CUSTOMER` roles enforced by `SecurityConfig` and Angular route guards (`adminGuard`, `customerGuard`, `authGuard`).
* **Admin Customer Management:** Admins can list customers, view customer details, and enable/disable accounts (`/api/admin/customers`).

### 2. Movies, Cinemas, Halls & Screenings (`MovieController`, `CinemaController`, `HallController`, `ScreeningController`, `SeatController`, `MediaController`)
* **Movie Catalog:** Browse active movies, filter by status/genre/search, view details, and manage full CRUD as an Admin.
* **Cloudinary Media Upload:** Admins upload movie posters and media via `/api/media/upload` (`CloudinaryService`).
* **Cinemas & Auto-Generated Hall Seats:** Creating or updating a cinema hall (`HallController`) automatically generates its seat grid (rows & seat numbers, `STANDARD` / `VIP` types).
* **Screenings & Live Seat Map:** Customers view showtimes by movie or cinema and fetch real-time seat availability (`GET /api/screenings/{screeningId}/seats`).

### 3. Seat Booking & Stripe Checkout (`BookingController`, `PaymentController`)
* **High-Concurrency Booking (`BookingService`):**
  1. Acquires a `PESSIMISTIC_WRITE` lock on each requested `Seat` (`SeatRepository.findByIdWithLock`).
  2. Verifies the seat belongs to the screening's hall and has no active (non-cancelled) ticket for that screening (`TicketRepository.existsActiveByScreeningAndSeat`).
  3. Creates a `Booking` (`BK-...`) and individual `Ticket` records.
  4. Generates a JSON QR payload + Base64 PNG QR image (`QrCodeService`) and records `TICKET_ISSUED` on the blockchain ledger.
  5. Publishes real-time WebSocket updates to `/topic/seats/{screeningId}`, `/topic/bookings`, and `/user/{customerId}/queue/notifications`.
* **Stripe Payments (`StripePaymentService`):** Supports `/api/payments/config`, `/api/payments/create-payment-intent`, and `/api/payments/confirm-payment` with Stripe Elements in the UI.
* **Booking Management & Cancellation:** Customers can view or cancel bookings/tickets (at least 2 hours before screening); admins can view, update, or delete bookings (cleaning up dependent resale listings and NFT stubs).

### 4. Gate Scanner & Ticket Validation (`ValidationController`, `TicketController`)
* **Staff QR Scanner:** Cinema staff scan QR codes via camera or image upload/import (`/admin/scanner`, `/admin/validation`).
* **Validation Rules (`ValidationService`):**
  * Looks up the ticket by `qrCodeData`.
  * Rejects tickets that are already `USED`, `CANCELLED`, `EXPIRED`, `LISTED_FOR_RESALE`, or whose screening `endTime` has already passed (automatically marking expired tickets and logging `TICKET_EXPIRED`).
  * Marks valid tickets `USED`, records `validatedAt` and `validatedBy`, logs `TICKET_VALIDATED`, and broadcasts live validation events over WebSocket (`/topic/validation`).
* **Ticket Holder Transfer & Download:** Customers can update a ticket's holder name (`PUT /api/tickets/{id}/holder`) and download their QR ticket image.

### 5. Blockchain Audit Ledger (`BlockchainController`, `BlockchainService`)
* Every ticket state transition is hashed (`SHA-256`) and chained in `blockchain_transactions` with `previousHash`, `transactionHash`, `transactionType`, `payload`, and `timestamp`.
* Admins can inspect the full audit trail and per-ticket transaction history at `/admin/blockchain` (`/api/blockchain/transactions`).

### 6. P2P Resale Marketplace & NFT Stubs (`ResaleController`, `NftStubController`)
* **Anti-Scalping Resale (`ResaleService`):**
  * Customers can list `ACTIVE` tickets at least 1 hour before the screening, with price strictly capped at `resalePrice <= originalFaceValue`.
  * When a buyer purchases a listing (`POST /api/resale/{id}/buy`), a new `Booking` (`RES-...`) is created for the buyer, the ticket is reassigned, a brand-new QR code is generated (revoking the seller's old QR code), `TICKET_RESOLD` is recorded, and the seller receives a real-time notification.
* **Commemorative NFT Stubs (`NftStubService`):**
  * After a ticket is validated (`USED`), customers can claim a digital collectible stub (`/customer/nft-stubs`, `POST /api/nft-stubs/claim/{ticketId}`).

### 7. In-Seat Concessions & Kitchen Display System (`ConcessionController`)
* **Customer Ordering:** Browse the concession menu (`/concessions`, `GET /api/concessions/menu`) and place snack/drink orders delivered directly to a ticket's hall and seat coordinates (`POST /api/concessions/orders`).
* **Kitchen Display System (KDS):** Staff view incoming orders (`/admin/concessions`) and advance statuses (`PENDING` → `PREPARING` → `READY` → `DELIVERED` / `CANCELLED` via `PATCH /api/concessions/orders/{id}/status`) with live customer notifications.

### 8. AI Movie Concierge & Sentiment Moderation (`AiController`)
* **AI Concierge (`/concierge`, `POST /api/ai/chat`):** Powered by Google Gemini 1.5 Flash (`GeminiApiService`) with live screening/seat context injection and a heuristic fallback when no API key is configured.
* **Smart Reviews & Sentiment (`MovieReviewService`):** Customers submit movie reviews (`POST /api/ai/movies/{movieId}/reviews`); the backend detects spoilers (`isSpoiler`), flags inappropriate content (`isFlagged`), classifies sentiment (`POSITIVE`, `NEGATIVE`, `MIXED`, `NEUTRAL`), and computes an aggregated movie sentiment summary (`GET /api/ai/movies/{movieId}/sentiment`).

### 9. Admin & Customer Dashboards (`AdminDashboardController`, `CustomerDashboardController`)
* **Admin Dashboard (`/admin/dashboard`, `/admin/statistics`):** Live revenue, tickets sold/used/cancelled, available seats, movie/cinema/hall/screening counts, and Chart.js visualizations.
* **Customer Dashboard (`/customer/dashboard`):** Upcoming screenings, active/used/cancelled ticket counts, and recently booked movies.

---

## 🚀 Tech Stack

### Backend
* **Framework:** Spring Boot 3.2.3 (Java 21)
* **Security:** Spring Security 6 + Stateless JWT (`jjwt 0.12.3`)
* **Database:** PostgreSQL 15 + Spring Data JPA / Hibernate
* **Cache / Broker:** Spring Data Redis + Spring WebSocket STOMP
* **External SDKs:** Stripe Java SDK (`24.23.0`), Cloudinary (`1.36.0`), ZXing (`3.5.2`), Google Gemini 1.5 Flash REST API

### Frontend
* **Framework:** Angular 18 (Standalone Components, Signals, Reactive Forms)
* **Styling:** Tailwind CSS 3 (Dark Cinema Theme `#070716`)
* **Charts & QR:** Chart.js + `ng2-charts`, `jsqr`
* **Realtime & Payments:** `@stomp/stompjs`, `sockjs-client`, Stripe.js

---

## 👥 Default Demo Credentials

| Role | Email | Password | Access Area |
|---|---|---|---|
| **Admin** | `admin@cinechain.com` | `Admin@CineChain2024!` | `/admin/dashboard` |
| **Customer** | `customer@cinechain.com` | `Password@123` | `/customer/dashboard` |

*(You can also register a new customer account at `/register`)*

---

## 🛠️ Running the Project

### Option 1: Full Stack with Docker Compose
```bash
git clone https://github.com/rezgui-yessin/cinechain-distributed-ticketing.git
cd cinechain-distributed-ticketing
docker compose up -d
```
* **Frontend:** `http://localhost:4200`
* **Backend API:** `http://localhost:8080`

### Option 2: Local Development (DB in Docker + Local Backend & Frontend)
```bash
# 1. Start PostgreSQL (port 5433) and Redis (port 6379)
docker compose up -d postgres redis

# 2. Run Spring Boot Backend (port 8080)
cd backend
./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run

# 3. Run Angular Frontend with API/WS proxy (port 4200)
cd ../frontend
npm install
npm start
```

---

## 🧪 Automated Test Suite

Run the end-to-end API test suite (`test_suite.js`, 57 endpoints):
```bash
node test_suite.js
# Or against a deployed URL:
TARGET_URL=https://your-backend-url node test_suite.js
```

---

## 📁 Repository Structure

```text
cinema/
├── backend/                               # Spring Boot 3.2.3 Java 21 application
│   ├── src/main/java/com/cinechain/
│   │   ├── config/                        # SecurityConfig, WebSocketConfig, RedisConfig, DataInitializer
│   │   ├── controller/                    # 19 REST & WebSocket controllers
│   │   ├── dto/                           # Request/Response & WebSocket payload DTOs
│   │   ├── entity/                        # 14 JPA entities (Booking, Ticket, Seat, Screening, etc.)
│   │   ├── enums/                         # Status & domain enums
│   │   ├── exception/                     # GlobalExceptionHandler & custom exceptions
│   │   ├── repository/                    # Spring Data JPA repositories with @EntityGraph / JOIN FETCH
│   │   ├── security/                      # JwtAuthFilter, JwtService, UserDetailsServiceImpl
│   │   └── service/                       # Core business logic (Booking, Resale, Validation, AI, Stripe, etc.)
│   ├── src/main/resources/application.yml
│   └── Dockerfile
├── frontend/                              # Angular 18 application
│   ├── src/app/
│   │   ├── core/                          # 15 HTTP/WS services, 3 route guards, JWT interceptor, models
│   │   ├── features/
│   │   │   ├── admin/                     # Dashboard, Movies, Cinemas, Halls, Screenings, Bookings, KDS, Scanner, Blockchain
│   │   │   ├── customer/                  # Dashboard, Browse Movies, My Tickets, Concessions, NFT Stubs, Profile
│   │   │   ├── public/                    # Home, Movie List/Detail/Reviews, Cinemas, Resale Marketplace, AI Concierge
│   │   │   ├── booking/                   # Seat Selection & Stripe Checkout Confirmation
│   │   │   └── auth/                      # Login, Register, Forgot Password
│   │   └── shared/                        # Navbar & shared UI components
│   ├── proxy.conf.json                    # Dev proxy for /api, /ws, /ws-native -> :8080
│   ├── nginx.conf                         # Docker Nginx config
│   ├── vercel.json                        # Vercel SPA routing
│   └── Dockerfile
├── docker-compose.yml                     # PostgreSQL, Redis, Backend, Frontend orchestration
├── init.sql                               # PostgreSQL initialization script
├── test_suite.js                          # End-to-end integration test suite (57 endpoints)
└── README.md
```

---

## 📄 License
This project is open-source and available under the [MIT License](LICENSE).
