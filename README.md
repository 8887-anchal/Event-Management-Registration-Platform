# EventSphere — Event Management & Registration Platform

A full-stack, multi-tenant **Event Management & Registration Platform** built with **Java 17 Spring Boot Microservices**, **Apache Kafka**, **MySQL 8**, **Docker**, and **React + TypeScript + Tailwind CSS**.

Organizations can sign up, create events, design custom no-code landing pages with drag-and-drop sections, build dynamic registration forms, manage ticket categories with concurrency-safe seat capacity, publish public event URLs, collect registrations, export CSVs, and issue QR code digital passes with asynchronous confirmation emails.

---

## Architecture & Tech Stack

### Backend (Java 17 • Spring Boot 3.3.5 • Spring Cloud 2023)
| Service | Port | Database | Responsibility |
| :--- | :---: | :--- | :--- |
| **`api-gateway`** | `8080` | — | Spring Cloud Gateway routing, CORS, security headers, correlation IDs, JWT validation, anti-header-spoofing, and Kafka-synced token revocation cache |
| **`auth-org-service`** | `8081` | `eventhub_auth` | Organization signup/login/logout, Platform Admin login, BCrypt password hashing (cost 12), JWT issuance, logo storage, org activation/deactivation |
| **`event-service`** | `8082` | `eventhub_events` | Events CRUD, No-Code Landing Page Builder configs, Dynamic Form schemas, Ticket Categories, atomic seat reservation/release, media uploads, event reports & moderation |
| **`registration-service`** | `8083` | `eventhub_registrations` | Participant registration, server-side dynamic form validation, signed QR payloads, participant search/filtering, CSV-injection-safe export, per-event analytics |
| **`notification-service`** | `8084` | `eventhub_notifications` | Kafka consumer (`registration.confirmed`, `organization.status-changed`), HTML confirmation email delivery via SMTP, idempotent `notification_logs` audit table |

### Frontend (React 18 • TypeScript • Vite • Tailwind CSS)
- Responsive across mobile, tablet, and desktop.
- No-code **Landing Page Builder** with **3 templates** (`Modern Summit`, `Tech Minimal`, `Vibrant Fest`), drag-and-drop + accessible up/down section reordering, live split preview, and full-screen preview.
- **Dynamic Form Builder & Renderer** supporting 10 field types (including `FILE_UPLOAD` and custom min/max validation rules).
- **QR Code Digital Ticket Pass** with PNG download & printable view.
- **Analytics & Management Hub** with registrations-over-time chart, search/filter, check-in toggle, and CSV export.

### Why These Choices?
- **Why MySQL 8 (Relational, Database-per-Service)?**
  Event registrations, ticket capacities, and multi-tenant ownership require **strong ACID transactions** and **atomic row-level updates** (`UPDATE ticket_categories SET registered_count = registered_count + 1 WHERE ... AND registered_count < capacity`) to guarantee **zero overselling** under concurrent registration bursts, while preserving clean microservice data isolation across `eventhub_auth`, `eventhub_events`, `eventhub_registrations`, and `eventhub_notifications`.
- **Why Apache Kafka?**
  Decouples participant checkout latency from external SMTP email delivery, synchronizes JWT logout revocations to the API Gateway in near real-time, and propagates organization activation/deactivation events cleanly across services.
- **Why Spring Cloud Gateway + Defense-in-Depth Security?**
  Centralizes CORS, security response headers, and gateway-level JWT verification, while downstream microservices independently re-verify JWTs and enforce server-side `organizationId` ownership checks on every resource.

---

## Database Schema / ER Diagram

```mermaid
erDiagram
    ORGANIZATIONS {
        bigint id PK
        string name
        string slug UK
        string email UK
        string phone
        string password_hash
        string logo_url
        string role
        boolean active
    }
    REVOKED_TOKENS {
        string jti PK
        bigint expires_at_epoch_millis
    }

    EVENTS {
        bigint id PK
        bigint organization_id
        string title
        string slug UK
        date event_date
        time start_time
        time end_time
        string mode
        string venue_location
        int max_registrations
        int total_registrations
        datetime registration_start
        datetime registration_end
        string status
        boolean org_active
    }
    EVENT_LANDING_CONFIGS {
        bigint id PK
        bigint event_id UK
        string template_id
        string hero_title
        string primary_color
        string accent_color
        string font_family
        longtext sections_json
    }
    EVENT_FORM_FIELDS {
        bigint id PK
        bigint event_id
        string field_key
        string label
        string field_type
        boolean required
        text options_json
        text validation_rules_json
        int sort_order
    }
    TICKET_CATEGORIES {
        bigint id PK
        bigint event_id
        string name
        int capacity
        int registered_count
        boolean active
    }
    EVENT_REPORTS {
        bigint id PK
        bigint event_id
        string reporter_email
        string reason
        string status
    }

    REGISTRATIONS {
        bigint id PK
        string registration_code UK
        bigint event_id
        bigint organization_id
        bigint ticket_category_id
        string attendee_name
        string attendee_email
        string attendee_phone
        longtext answers_json
        string qr_payload
        boolean checked_in
        datetime created_at
    }
    NOTIFICATION_LOGS {
        bigint id PK
        string message_id UK
        string event_type
        string recipient_email
        string status
        datetime created_at
    }

    EVENTS ||--|| EVENT_LANDING_CONFIGS : "has"
    EVENTS ||--o{ EVENT_FORM_FIELDS : "defines"
    EVENTS ||--o{ TICKET_CATEGORIES : "offers"
    EVENTS ||--o{ EVENT_REPORTS : "receives"
```

---

## Quick Start (Docker Compose — Recommended)

### Prerequisites
- Docker Desktop (with Docker Compose v2)

### Steps
1. Copy the environment template:
   ```bash
   cp .env.example .env
   ```
2. Start the full stack (MySQL 8, Kafka KRaft, Mailpit SMTP UI, all 5 Spring Boot microservices, and React/Nginx):
   ```bash
   docker compose up --build
   ```
3. Access the application:
   - **Frontend Web App**: `http://localhost:5173`
   - **API Gateway**: `http://localhost:8080`
   - **Mailpit Email Inbox UI** (view confirmation emails locally): `http://localhost:8025`
   - **Demo Published Event**: `http://localhost:5173/event/techfest-2027`

---

## Local Development Setup (Without Full Docker App Containers)

### Prerequisites
- Java 17+
- Apache Maven 3.9+
- Node.js 20.19+ & npm
- MySQL 8 & Kafka (can run via `docker compose up -d mysql kafka mailpit`)

### Steps
> Services run outside Docker use the default database password `eventhub_dev_password`. If you changed `MYSQL_PASSWORD` in `.env`, export the same value in each terminal.

1. Start infrastructure containers:
   ```bash
   docker compose up -d mysql kafka mailpit
   ```
2. Run backend unit/integration tests:
   ```bash
   cd backend
   mvn test
   ```
3. Start each microservice in separate terminals (or IDE):
   ```bash
   mvn -pl auth-org-service spring-boot:run
   mvn -pl event-service spring-boot:run
   mvn -pl registration-service spring-boot:run
   mvn -pl notification-service spring-boot:run
   mvn -pl api-gateway spring-boot:run
   ```
4. Start the React frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```

---

## Security Notes & Known Limits

- Only the frontend (`5173`) and API gateway (`8080`) are reachable from the network. Backend services are internal to Docker; MySQL, Kafka and Mailpit listen on `127.0.0.1` only.
- The default JWT secret, internal secret and seeded passwords are **for local demos only**. Replace them before any deployment.
- Login throttling is in memory (per instance, keyed by email). There is no rate limit on public registration or upload endpoints yet.
- Kafka events are published best-effort. A transactional outbox would guarantee delivery.
- Uploaded participant files are readable by anyone who has the unguessable link.

## Test Credentials (Seeded Automatically)

| Account Type | Portal | Email | Password |
| :--- | :--- | :--- | :--- |
| **Demo Organization** | `/login` | `demo@techspark.org` | `DemoOrg@123456` |
| **Platform Admin (Bonus)** | `/admin/login` | `admin@eventsphere.io` | `Admin@123456` |

> You can also click **"Fill Demo Credentials"** on either login page or register a brand-new organization at `/signup`.

---

## Features Checklist

### Core Modules (1–9)
- [x] **Organization Registration & Auth**: Signup (with logo upload), login, logout (JWT revocation via DB + Kafka), strict server-side multi-tenant access control.
- [x] **Organization Dashboard**: Total events, active events, total registrations, upcoming vs past events, recent registrations feed, quick create action.
- [x] **Event Creation**: Step-by-step wizard for details, schedule, online/offline/hybrid mode, organizer contact, banner & logo uploads.
- [x] **Landing Page Builder (Most Important)**: Headings, highlights, custom banners, all 7 sections (`About`, `Schedule`, `Speakers`, `Sponsors`, `Venue`, `FAQs`, `Contact`), reorderable sections, colors & fonts customization, live split preview & full-screen preview.
- [x] **Dynamic Registration Form Builder**: All 9 core field types (`short_text`, `long_text`, `email`, `phone`, `number`, `dropdown`, `radio`, `checkbox`, `date`), mandatory/optional toggle, custom options, client & server validation.
- [x] **Ticket Categories & Capacity**: Multiple free ticket categories, per-category & event-wide limits, registration start/end dates, live remaining seats, automatic & concurrency-safe cutoff.
- [x] **Publishing & Public Link**: Unique readable slug URL (`/event/:slug`), no-login visitor access, publish/unpublish/close registrations.
- [x] **Participant Registration**: Stores all dynamic fields, unique `REG-YYYY-XXXXXX` ID, confirmation page, asynchronous HTML confirmation email via Kafka.
- [x] **Event Management Dashboard**: Per-event stats, category breakdown, participant search (name/email/phone/code), filter by ticket category & date range, CSV export (formula-injection protected), edit/cancel/delete actions.

### Bonus Features Implemented
- [x] **Platform Admin Panel**: Separate admin login (`/admin/login`), platform-wide stats, activate/deactivate organizations, take down/restore reported events.
- [x] **Multiple Landing Page Templates**: 3 distinct layouts (`Modern Summit`, `Tech Minimal`, `Vibrant Fest`).
- [x] **Drag-and-Drop Section Reordering**: HTML5 drag-and-drop alongside accessible up/down buttons.
- [x] **Downloadable QR Code Ticket Pass**: High-DPI PNG QR code download + printable confirmation pass + organizer check-in toggle.
- [x] **Registrations-Over-Time Chart**: Daily registration bar chart in Event Overview & Analytics.
- [x] **File Upload Dynamic Form Field**: Visitors can attach PDF/image documents during registration.
- [x] **Bonus Media & Validation Rules**: Multiple event gallery images, promo video link, min/max length & number range validation rules.
- [x] **Automated Backend Tests**: JUnit 5 & Spring Boot tests across `auth-org-service`, `event-service`, `registration-service`, and `notification-service`.

---

## Assumptions Made
1. **Free Events Only**: Per assignment scope, no payment gateway is integrated; ticket categories manage seat allocation and audience tiers.
2. **File Storage**: Uploaded logos, banners, gallery images, and participant attachments are stored in a shared local/Docker volume (`/app/uploads`) served securely via authenticated upload & UUID-named endpoints to keep local/Docker setup zero-dependency (easily swappable to S3/Cloudinary).
3. **Email Sandbox**: `docker-compose.yml` bundles **Mailpit** (`localhost:8025`) for instant local email inspection; production Gmail SMTP / SendGrid / Mailtrap / Resend credentials can be configured in `.env`.
4. **Known Considerations**: In standalone local mode without Kafka running, services log a non-blocking warning on event publish so core CRUD flows remain testable even when infrastructure containers are stopped.
