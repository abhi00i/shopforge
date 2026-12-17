# 05 · Turning this into a stronger resume

## Resume bullets (edit the numbers after you measure them)
**ShopForge – E-commerce Backend** · Java 21, Spring Boot 3, PostgreSQL, Redis, RabbitMQ, Docker, JWT · *link to live API + GitHub*
* Built a modular REST backend (auth, catalogue, cart, orders, inventory, payments) with JWT + refresh-token rotation and role-based access control.
* Eliminated overselling with atomic conditional SQL updates and consistent lock ordering; proved with a 20-concurrent-buyer integration test.
* Implemented idempotent checkout/payment (Idempotency-Key, advisory + row locks, unique constraints) so client retries never double-charge or double-order.
* Added Redis cache-aside for catalogue reads, RabbitMQ event pipeline with retries, dead-letter queue and consumer de-duplication, and a scheduler that releases stock from unpaid orders.
* Containerised with a multi-stage Docker build, CI on GitHub Actions (Testcontainers), and deployed to the cloud with Flyway-managed schema.

## Interview talking points
| Question | Your answer (short) |
|---|---|
| How do you stop two people buying the last item? | One SQL statement `UPDATE … WHERE quantity >= :qty`; Postgres locks the row, second buyer updates 0 rows → 409. Plus `CHECK (quantity >= 0)` as a last line of defence. |
| What is idempotency and why here? | Same request repeated gives the same result. Mobile apps retry on timeouts; the `Idempotency-Key` + unique constraint + lock guarantees one order/charge. |
| Why publish events after commit? | Otherwise consumers could see an order that later rolled back. Weakness: lost event if broker is down → outbox pattern (next step). |
| Optimistic vs pessimistic locking? | Optimistic (`@Version`) for rare conflicts (admin edits); pessimistic (`FOR UPDATE`) for hot rows where conflict is likely (order status during pay/cancel/expiry). |
| Why Redis cache with a TTL and eviction? | Catalogue reads dominate; cache-aside + evict on update keeps data fresh; TTL bounds staleness. |
| JWT downsides? | Cannot revoke an access token before expiry → short TTL (15 min) + revocable refresh tokens in Redis. |
| What would you change at 100× scale? | Outbox, read replicas, separate payment service, ShedLock/queue for jobs, rate limiting, observability (metrics, tracing). |

## Where to grow this project (each is a resume line)
1. Real Razorpay/Stripe adapter implementing `PaymentGateway` (test mode keys in env vars).
2. Transactional outbox table + relay job.
3. Rate limiting with Redis; account lockout.
4. Prometheus metrics + Grafana dashboard screenshot in README.
5. Simple React/Lovable frontend calling the live API.
6. k6 load test results (requests/s, p95 latency) in README.
