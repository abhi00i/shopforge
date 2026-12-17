# ShopForge — production-style e-commerce backend

Java 21 · Spring Boot 3.5 · PostgreSQL · Redis · RabbitMQ · Spring Security (JWT) · Docker · Flyway · Testcontainers

A modular-monolith REST backend that demonstrates the problems real e-commerce systems must solve:
**no overselling under concurrency, idempotent checkout and payment, async processing, caching, RBAC.**

## Features
| Area | What is implemented |
|---|---|
| Auth | Register/login, BCrypt, short-lived JWT access token (15 min) + rotating refresh token stored in Redis, logout |
| RBAC | `USER` and `ADMIN` roles, enforced with `@PreAuthorize`; first admin created from env vars |
| Products | CRUD (admin), soft delete, search + pagination, optimistic locking (`@Version`), Redis cache-aside |
| Inventory | Atomic `UPDATE ... WHERE quantity >= :qty` (no overselling), admin stock adjustment, DB `CHECK (quantity >= 0)` |
| Cart | Atomic upsert (`ON CONFLICT`), quantity limits, live totals |
| Orders | Idempotent checkout (`Idempotency-Key`), price snapshots, cancel, auto-expiry of unpaid orders (scheduler) |
| Payments | Gateway interface + mock provider, idempotent pay, HMAC-signed webhook |
| Async | RabbitMQ topic exchange, retries, dead-letter queue, de-duplicating consumer, publish-after-commit |
| Quality | Global RFC 7807 error handling, Flyway migrations, Swagger UI, unit + integration tests, GitHub Actions CI |

## Architecture
```
Client ──HTTP──▶ Spring Boot app ──JDBC──▶ PostgreSQL   (source of truth, row locks, constraints)
 (Swagger)         │  ├─ security (JWT filter)
                   │  ├─ product / inventory / cart / order / payment modules
                   │  ├──────────────▶ Redis      (product cache, refresh tokens, event de-dup)
                   │  └──────────────▶ RabbitMQ   (order.created / order.paid / order.cancelled)
                   │                        └──▶ consumer (notifications) ──fail x3──▶ dead-letter queue
                   └─ scheduler: cancels unpaid orders after 15 min and returns stock
```

**Checkout flow (all in one DB transaction):**
`advisory lock (user+key)` → `replay if key already used` → `for each cart line: atomic stock decrement`
→ `create order + items (price snapshot)` → `clear cart` → **after commit** publish `order.created`.
Any failure rolls everything back, including already-reserved stock.

## Folder structure
```
shopforge/
├─ pom.xml                      Maven build + dependencies
├─ Dockerfile                   multi-stage, non-root image
├─ docker-compose.yml           Postgres, Redis, RabbitMQ (+ the app with --profile app)
├─ .env.example                 template of required settings (NO real secrets)
├─ .github/workflows/ci.yml     build + all tests on every push
├─ .devcontainer/               one-click cloud dev environment (GitHub Codespaces)
├─ .vscode/                     recommended extensions/settings
├─ docs/                        step-by-step guides (start with 01)
└─ src/
   ├─ main/java/com/shopforge/
   │   ├─ common/      errors, pagination, idempotency-key validation
   │   ├─ config/      OpenAPI, admin bootstrap
   │   ├─ security/    JWT service + filter, security rules
   │   ├─ user/ auth/  accounts, login, refresh tokens
   │   ├─ product/ inventory/ cart/ order/ payment/   business modules (controller→service→repository)
   │   └─ messaging/   RabbitMQ config, publisher, consumer
   ├─ main/resources/  application.yml, db/migration/V1__init.sql
   └─ test/java/       unit tests (*Test) + Docker-based integration tests (*IT)
```

## Start here
1. `docs/01-OFFICE-SETUP.md` – set up and run (office PC, no admin rights, no Git)
2. `docs/02-GITHUB-UPLOAD-AND-TRANSFER.md` – upload from the browser, continue at home
3. `docs/03-DEPLOY-ONLINE.md` – put it on the internet
4. `docs/04-DEPENDENCIES.md` – every tool and library, and why
5. `docs/05-RESUME-GUIDE.md` – resume bullets and interview talking points

## Try the API (Swagger)
Open `http://localhost:8080/swagger-ui.html` (or your deployed URL + `/swagger-ui.html`):
1. `POST /api/auth/login` with the admin email/password from your `.env` → copy `accessToken`.
2. Click **Authorize**, paste the token. 3. `POST /api/products` (admin) → copy the product `id`.
4. Register a normal user via `/api/auth/register`, authorize with *that* token.
5. `POST /api/cart/items` → `POST /api/orders` (header `Idempotency-Key: any-unique-text`) → `POST /api/orders/{id}/pay`
   with `{"paymentToken":"tok_ok"}` (`tok_fail` simulates a declined card).

| Method & path | Who | Purpose |
|---|---|---|
| POST `/api/auth/register` `/login` `/refresh` `/logout` | public | accounts and tokens |
| GET `/api/me` | user | who am I |
| GET `/api/products`, `/api/products/{id}` | public | browse (cached) |
| POST/PUT/DELETE `/api/products` | admin | manage catalogue |
| GET `/api/inventory/{productId}` / PATCH (admin) | user / admin | stock |
| GET/POST/PUT/DELETE `/api/cart...` | user | cart |
| POST `/api/orders` · GET `/api/orders` `/{id}` · POST `/{id}/cancel` | user | orders |
| POST `/api/orders/{id}/pay` | user | payment (idempotent) |
| POST `/api/payments/webhook` | provider | HMAC-signed callback |
| GET `/api/admin/orders` | admin | all orders |

## Tests
* `mvn test` – fast unit tests (no Docker).
* `mvn verify` – also runs integration tests against real Postgres/Redis/RabbitMQ containers (needs Docker; GitHub Actions and Codespaces have it). Highlights: 20 buyers fighting for 5 units → exactly 5 orders; 6 simultaneous checkouts with the same key → 1 order.

## Security rules of this repo
Real secrets are never stored in the repo: `.env` is git-ignored, `application.yml` has no secret defaults, `.env.example` only has `CHANGE_ME`. Secrets are supplied by environment variables (Codespaces secrets, Render dashboard) or by a `.env` kept **outside** the project folder.

## Known limitations / next steps (good interview talking points)
* Events are published after commit; if RabbitMQ is down that moment the event is lost → **transactional outbox**.
* Payment gateway is called inside the DB transaction (simple, safe) → split into reserve/charge/confirm at scale.
* Add: login rate limiting (Redis), refresh-token hashing, CORS config for a frontend, Micrometer/Prometheus metrics, ShedLock for the scheduler, product search with Postgres full-text, Razorpay/Stripe adapter implementing `PaymentGateway`.
* Upgrade path: Spring Boot 4.x.
