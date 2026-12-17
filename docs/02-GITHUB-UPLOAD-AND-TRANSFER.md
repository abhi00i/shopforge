# 02 · Upload with the GitHub website, and continue at home

## Part 1 — First upload (office, browser only)
1. Sign in at https://github.com → **+** (top right) → **New repository**. Name: `shopforge`. Choose **Public** (recruiters can see it; the repo contains no secrets) or Private. **Do not** tick "Add a README". Click **Create repository**.
2. Unzip `shopforge.zip` to `C:\dev\shopforge` (right-click → Extract All).
3. **Safety check (30 seconds).** In PowerShell:
```powershell
cd C:\dev\shopforge
Get-ChildItem -Force -Recurse -File | Where-Object { $_.Name -like ".env*" -or $_.Name -like "*.pem" -or $_.Name -like "*.key" } | Select-Object FullName
```
Only `.env.example` may appear. If you ever see `.env`, move it to `C:\dev\shopforge-secrets\`.
4. On the new repo page click **uploading an existing file**. Open `C:\dev\shopforge` in File Explorer (View → Show → *Hidden items* ON) and drag these into the browser: `src`, `docs`, `.github`, `.devcontainer`, `.vscode`, and the files `pom.xml`, `README.md`, `Dockerfile`, `docker-compose.yml`, `.dockerignore`, `.gitignore`, `.gitattributes`, `.env.example`.
   * Never drag a `target` folder if one exists.
   * GitHub accepts about 100 files per upload. If it complains, upload in two rounds (first `src`, then the rest).
   * Wait until every file shows in the list before committing.
5. Commit message `Initial commit`, keep "Commit directly to the main branch", click **Commit changes**.
6. Open the **Actions** tab. The **CI** workflow compiles the code and runs all tests (including the Docker-based ones). Green tick = good. **Red cross: open the run, copy the error text, and send it to me — I'll fix it.** (I could not download Maven libraries in my workspace, so this first run is the real compile check.)

## Part 2 — Daily routine at the office (no Git)
* **Changed or new files:** open the repo → navigate to the same folder → **Add file → Upload files** → drop the file(s). Same path + same name = GitHub replaces the old version. Windows tip: in File Explorer sort by *Date modified* to see what you touched today.
* **Deleted files:** open the file on GitHub → `⋯` menu → **Delete file** → commit.
* **Simpler alternative:** work inside Codespaces (Path A of doc 01). It has Git built in, so you click *Commit* and *Sync* — nothing to upload manually.
* Always commit with a meaningful message ("Add refund endpoint"). Recruiters read your commit history.

## Part 3 — Continue on your personal laptop
One-time setup (see Path C in doc 01 for installs):
```powershell
git config --global user.name  "Your Name"
git config --global user.email "your-github-email@example.com"
cd C:\dev
git clone https://github.com/<your-username>/shopforge.git
mkdir shopforge-secrets
copy shopforge\.env.example shopforge-secrets\.env     # fill in your values; never put real secrets in the repo
code shopforge
```
Git opens a browser window to sign in the first time. Then daily:
```powershell
cd C:\dev\shopforge
git pull                          # ALWAYS first: get what you uploaded from the office
# ... code, run, test ...
git add .
git status                        # make sure no .env or target/ is listed
git commit -m "Describe what you changed"
git push
```

## Part 4 — Getting the latest code back to the office
Without Git: repo page → green **Code** → **Download ZIP** → extract over `C:\dev\shopforge` (your secrets are safe because they live in `C:\dev\shopforge-secrets`). Or just open a Codespace, which is always current.

## Rules that prevent lost work
1. Work in one place at a time. Before you start: home = `git pull`; office = download ZIP or use Codespaces.
2. Finish the day by pushing/uploading, never leave changes only on one PC.
3. Secrets live only in `shopforge-secrets\.env`, Codespaces/Render settings, or your password manager — never in the repo, chat, or screenshots.
4. If a secret ever reached GitHub, treat it as stolen: change it at the provider, then generate a new one.
