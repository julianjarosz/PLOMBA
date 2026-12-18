# Daily Workflow

How we work day-to-day with Jira, Git, and the shared Azure CI VM.

---

## 1. Jira & Git Workflow

1. **Pick a task** in Jira (`KAN`) → set **Assignee** to yourself → move to **In Progress**.
   *(Keep max 1–2 items `In Progress` per person.)*
2. **Branch from `main`** using the Jira key:
   ```bash
   git checkout main && git pull
   git checkout -b feat/KAN-63-create-report
   ```
   Prefixes: `feat/`, `fix/`, `chore/`, `docs/`.
3. **Commit frequently** using Conventional Commits + Jira Smart Commits:
   ```bash
   git commit -m "feat(KAN-63): add POST /api/reports endpoint #time 1h 30m"
   ```
   Rules (enforced by `.githooks/commit-msg` and `.githooks/pre-commit`):
   * Jira key must be **UPPERCASE** (`KAN-63`).
   * `#time` uses integer units `w`, `d`, `h`, `m` (e.g. `1h 30m`, `45m`) on the first line.
   * Your `git config user.email` must match your Jira account email.
   * Java files are auto-formatted by Spotless on commit (stage whole files, not partial hunks).
4. **Tests & API contract:** add unit/integration tests and update [`contracts/openapi.yaml`](contracts/openapi.yaml) in the same PR.
5. **Pull Request & Merge:**
   * Never push directly to `main`. Include `KAN-XX` in the PR title.
   * Require **1 reviewer approval** + green **Jenkins CI**.
   * After merge to `main`, Jenkins automatically builds the Docker image and deploys to k3s (see [`Jenkinsfile`](Jenkinsfile)).
   * Verify logged time in Jira and move the issue to **Done**.

---

## 2. Azure CI VM & Local Backend Build

Nexus and Jenkins run on the shared Azure VM (`plomba-vm`), accessible only via SSH tunnel.

### Step 1: Start the VM
* **Azure Portal:** https://portal.azure.com (`<index>@pw.edu.pl`) → Virtual machines → **`plomba-vm`** → **Start**. Wait 2–3 min.
* **Azure CLI:**
  ```bash
  az login
  az vm start -g plomba-rg -n plomba-vm
  ```

### Step 2: Open SSH Tunnel
Keep this terminal open while working:
```bash
ssh -N -L 8081:localhost:8081 -L 8082:localhost:8082 plomba-vm
```
* **Nexus:** http://localhost:8081
* **Jenkins:** http://localhost:8082

### Step 3: Build & Run Backend Locally
```bash
export NEXUS_URL=http://localhost:8081
cd PLOMBA/plomba
sh mvnw -s ../../maven-settings.xml clean verify
java -jar target/plomba-0.0.1-SNAPSHOT.jar
```
Verify at http://localhost:8080/hello (`Ctrl+C` to stop).
For mobile app setup, see [`mobile/README.md`](mobile/README.md).

### Step 4: Stop the VM After Work (IMPORTANT)
Check team chat first. If nobody else is working:
1. Close the SSH tunnel (`Ctrl+C`).
2. **Deallocate** the VM to stop billing:
   * **Azure Portal:** `plomba-vm` → **Stop** → verify status is **`Stopped (deallocated)`**.
   * **Azure CLI:**
     ```bash
     az vm deallocate -g plomba-rg -n plomba-vm
     ```
   *Never use `az vm stop` or `sudo shutdown` inside the VM — Azure keeps charging compute credits.*
