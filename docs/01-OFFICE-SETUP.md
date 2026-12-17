# 01 · Setup on your office PC (VS Code only, no Git, no admin rights)

Pick **one** path. Path A is recommended: it needs only a web browser.

| | Path A: GitHub Codespaces | Path B: portable tools + free cloud services | Path C: full local (home laptop) |
|---|---|---|---|
| Installs | nothing | JDK + Maven (unzip only) | Git, JDK, Maven, Docker Desktop |
| Needs Docker | no (runs in the cloud) | no | yes |
| Best for | office | office if Codespaces is blocked | home |

---
## Path A — GitHub Codespaces (recommended)
A Codespace is a VS Code in your browser, running on a cloud machine that already has Java 21, Maven, Docker and Git (configured by `.devcontainer/devcontainer.json`).
GitHub gives free personal accounts a monthly allowance of Codespaces hours (check `github.com/settings/billing`). Stop the Codespace when you finish.

1. Create a free account at https://github.com/signup.
2. Do the upload steps in `02-GITHUB-UPLOAD-AND-TRANSFER.md` (Part 1) so the project is in a repo.
3. On the repo page click the green **Code** button → **Codespaces** tab → **Create codespace on main**. Wait 2–4 minutes; VS Code opens in the browser. Click **Install** if it suggests the Java extensions.
4. In the Codespace open the terminal (**Terminal → New Terminal**) and run, one line at a time:
```bash
cp .env.example .env
echo "JWT_SECRET=$(openssl rand -base64 48)"
echo "PAYMENT_WEBHOOK_SECRET=$(openssl rand -hex 24)"
echo "DB_PASSWORD=$(openssl rand -hex 16)"
echo "REDIS_PASSWORD=$(openssl rand -hex 16)"
echo "RABBIT_PASSWORD=$(openssl rand -hex 16)"
echo "ADMIN_PASSWORD=$(openssl rand -hex 12)"
```
5. Open `.env` (click it in the left file list). Paste each generated value over the matching `CHANGE_ME`. Keep `ADMIN_PASSWORD` somewhere safe. Save with Ctrl+S. (`.env` is git-ignored, so it is never uploaded.)
6. Start the databases and broker: `docker compose up -d` then `docker compose ps` (all should say *healthy*; wait a little if not).
7. Run the app: `mvn spring-boot:run`. Wait for `Started ShopForgeApplication`.
8. A popup offers port 8080 — click **Open in Browser**, add `/swagger-ui.html` to the address. (Or open the **Ports** tab.)
9. Run the tests: `mvn verify` (first run downloads libraries, takes several minutes).

You can also commit and push from inside the Codespace (Source Control icon on the left), so no manual uploading is needed.

---
## Path B — office PC with portable tools
Docker is usually not allowed on office PCs, so Postgres/Redis/RabbitMQ come from free cloud services. Free-plan limits change, so check each site's current terms.

### B1. Portable Java and Maven (no installer, no admin)
1. Create folders: open **PowerShell** (Start menu → type PowerShell) and run:
```powershell
mkdir C:\dev\tools; mkdir C:\dev\shopforge-secrets
```
2. Download **Temurin JDK 21 → Windows x64 → .zip** from https://adoptium.net/temurin/releases/?version=21 . Extract it so that `C:\dev\tools\jdk-21\bin\java.exe` exists (rename the extracted folder to `jdk-21`).
3. Download **Apache Maven → Binary zip archive** from https://maven.apache.org/download.cgi . Extract so that `C:\dev\tools\maven\bin\mvn.cmd` exists (rename the folder to `maven`).
4. In every new VS Code terminal, paste these three lines first (they last until you close the terminal):
```powershell
$env:JAVA_HOME="C:\dev\tools\jdk-21"
$env:Path="$env:JAVA_HOME\bin;C:\dev\tools\maven\bin;$env:Path"
java -version; mvn -v
```
Both commands must print a version (Java 21.x, Maven 3.9.x).

### B2. VS Code extensions
Open VS Code → press **Ctrl+Shift+X** → search and **Install**: *Extension Pack for Java* (Microsoft), *Spring Boot Extension Pack* (VMware). If VS Code cannot find Java: **Ctrl+Shift+P** → "Preferences: Open User Settings (JSON)" → add `"java.jdt.ls.java.home": "C:\\dev\\tools\\jdk-21",` then restart VS Code. (User settings are not part of the project, so the project stays portable.)

### B3. Free cloud services
| Service | Sign up | You need to copy |
|---|---|---|
| PostgreSQL | https://neon.tech | host, database, user, password → `DB_URL=jdbc:postgresql://<host>/<database>?sslmode=require`, `DB_USER`, `DB_PASSWORD` |
| Redis | https://upstash.com (Redis) | endpoint, port, password → `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD`, set `REDIS_SSL=true` |
| RabbitMQ | https://www.cloudamqp.com (free plan) | host, user, password, vhost, TLS port 5671 → `RABBIT_HOST`, `RABBIT_PORT=5671`, `RABBIT_USER`, `RABBIT_PASSWORD`, `RABBIT_VHOST`, `RABBIT_SSL=true` |

### B4. Create your secrets file (outside the project folder)
```powershell
copy C:\dev\shopforge\.env.example C:\dev\shopforge-secrets\.env
code C:\dev\shopforge-secrets\.env
```
Fill in the values from B3. Generate the app secrets with PowerShell and paste them into the file:
```powershell
function New-Secret($n) { $b = New-Object byte[] $n; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b) }
"JWT_SECRET=" + (New-Secret 48)
"PAYMENT_WEBHOOK_SECRET=" + (New-Secret 24)
"ADMIN_PASSWORD=" + (New-Secret 12)
```
The app automatically reads `..\shopforge-secrets\.env`, so the real secrets never sit inside the folder you upload.

### B5. Run
In the VS Code terminal (after the three PATH lines from B1), from the project folder:
```powershell
cd C:\dev\shopforge
mvn spring-boot:run
```
Open http://localhost:8080/swagger-ui.html . Unit tests: `mvn test` (no Docker needed). Integration tests (`mvn verify`) need Docker — they run automatically on GitHub (Actions tab) after each upload.

---
## Path C — full local setup (home laptop, Windows)
Open PowerShell and run each line (Windows 10/11 with winget):
```powershell
winget install -e --id Git.Git
winget install -e --id EclipseAdoptium.Temurin.21.JDK
winget install -e --id Microsoft.VisualStudioCode
winget install -e --id Docker.DockerDesktop
```
Install Maven as in B1 step 3 (extract to `C:\dev\tools\maven`, add its `bin` to your user PATH). Restart the PC once (Docker Desktop requires it), start Docker Desktop and wait for "Engine running". Install the VS Code extensions from B2. Then:
```powershell
mkdir C:\dev\shopforge-secrets
copy C:\dev\shopforge\.env.example C:\dev\shopforge-secrets\.env     # fill it in (generate secrets as in B4)
cd C:\dev\shopforge
docker compose --env-file ..\shopforge-secrets\.env up -d
mvn spring-boot:run
```
Everything (app + databases) in containers: `docker compose --env-file ..\shopforge-secrets\.env --profile app up -d --build`. Stop: `docker compose --env-file ..\shopforge-secrets\.env down` (add `-v` to also delete data).

---
## Troubleshooting
| Symptom | Fix |
|---|---|
| `'mvn' is not recognized` | Re-paste the PATH lines (B1 step 4) in the *same* terminal |
| `JWT_SECRET must be base64 of at least 32 random bytes` | Regenerate it with the commands above |
| `Could not resolve placeholder 'DB_URL'` | The `.env` file is not found: check the path `..\shopforge-secrets\.env` (or `.env` in a Codespace) |
| `Connection refused` to 5432/6379/5672 | Infra not running: `docker compose ps`, or check cloud-service host/port |
| Port 8080 busy | Add `PORT=8081` to your `.env` |
| Testcontainers: "client version 1.32 is too old" | Newer Docker needs newer Testcontainers: set `<testcontainers.version>` in `pom.xml` properties to the latest 1.21.x/2.x |
| Login returns 401 for the admin | `ADMIN_EMAIL/ADMIN_PASSWORD` were empty on the first start. The admin is only created when the email does not exist yet; fix `.env` and restart |
