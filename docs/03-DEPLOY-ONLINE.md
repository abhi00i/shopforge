# 03 · Deploy ShopForge online (not localhost)

Target: **Render** (Docker web service) + **Neon** (Postgres) + **Upstash** (Redis) + **CloudAMQP** (RabbitMQ). Free plans change often; check each site's current limits. The same Dockerfile also runs on Railway, Fly.io, AWS ECS, or Azure.

## Steps
1. Create the three cloud services as in `01-OFFICE-SETUP.md` section B3. For a public deployment create **fresh** instances (do not reuse the dev ones) and fresh secrets.
2. Make sure the repo is on GitHub and the **CI** run is green.
3. Sign up at https://render.com with GitHub → **New +** → **Web Service** → pick the `shopforge` repo.
4. Settings: **Language/Runtime: Docker**, **Instance type: Free** (or Starter), **Health Check Path: `/actuator/health`**.
5. **Environment** → add these variables one by one (values from your cloud services and secrets generator):
`DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, `REDIS_SSL=true`, `RABBIT_HOST`, `RABBIT_PORT=5671`, `RABBIT_USER`, `RABBIT_PASSWORD`, `RABBIT_VHOST`, `RABBIT_SSL=true`, `JWT_SECRET`, `PAYMENT_WEBHOOK_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`.
6. **Create Web Service.** The first build takes about 5–10 minutes. When the log shows `Started ShopForgeApplication`, open `https://<your-service>.onrender.com/swagger-ui.html`.
7. Every later upload/push to `main` redeploys automatically.

## What to expect on the free tier
* The service sleeps after ~15 min without traffic; the first request then takes ~1 min. Fine for a portfolio — say so in your README or warm it up before an interview.
* ~512 MB RAM: `JAVA_OPTS` in the Dockerfile already uses `MaxRAMPercentage=70` and the SerialGC. If you see `OutOfMemory`, add env var `JAVA_OPTS=-XX:MaxRAMPercentage=65 -XX:+UseSerialGC -Xss512k`, or move to the paid tier.
* Flyway creates all tables automatically on first start.

## Before you show it to recruiters
- [ ] Put the live URL at the top of the README and on your resume.
- [ ] Change the admin password if you ever shared it; keep `ADMIN_PASSWORD` out of screenshots.
- [ ] Optional: seed demo products through Swagger (admin token) so the catalogue is not empty.
- [ ] Optional: custom domain (Render → Settings → Custom Domains) — HTTPS is automatic.

## Testing the webhook in production
Compute an HMAC-SHA256 hex of the exact JSON body using `PAYMENT_WEBHOOK_SECRET` and send it as `X-Signature`. In a Codespace/Linux terminal:
```bash
BODY='{"providerRef":"mock_xxx","status":"SUCCEEDED"}'
SIG=$(printf '%s' "$BODY" | openssl dgst -sha256 -hmac "$PAYMENT_WEBHOOK_SECRET" -hex | awk '{print $NF}')
curl -X POST https://<your-service>.onrender.com/api/payments/webhook -H "X-Signature: $SIG" -H "Content-Type: application/json" -d "$BODY"
```
