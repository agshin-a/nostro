# NST-39 · Local CI with Jenkins in Docker

- **Old ID:** NOS-002
- **Epic:** Cross-service (DevOps track)
- **Type:** Task
- **Status:** ⬜ To do (start after NST-9 is merged)
- **Assignee:** Agshin
- **Depends on:** NST-9 merged (so `main` has tests that CI can run)
- **Decided 2026-11-10 (owner):** Jenkins first, locally in Docker, before GitHub Actions. It changes the order agreed on 2026-10-17. Reason: banks use Jenkins, and the owner wants hands-on practice with it. No admin rights are needed: Jenkins runs as a container, like Postgres.

## Why we do this (the business reason)

Today a test runs only when you remember to run it, on your laptop. A bank cannot depend on that. **CI (continuous integration)** means a machine, not a person, builds and tests **every** change, in a clean place, the same way every time. If a test is red, everyone sees it before the change reaches `main`.

In this ticket that machine is **Jenkins**, running on your Mac in Docker.

## Story

As the Nostro developer, I want Jenkins to build and test my branch on its own after I push, so that I see a red or green result without running anything by hand.

## Words you will meet (read this first)

- **CI:** build and test every change, automatically. **CD** (continuous delivery or deployment) is the next part: put the tested change on a server. CD is **not** in this ticket.
- **Jenkins controller:** the Jenkins server itself: the web page, the settings, the job list. In our setup it is one container.
- **Agent** (or **node**): a machine that runs the builds. Big teams have many. We use only the controller's own **built-in node**.
- **Executor:** one "build slot" on a node. Two executors = two builds at the same time.
- **Job** (or **project**): one thing Jenkins knows how to do, for example "build the nostro repo".
- **Build:** one run of a job. It gets a number: `#1`, `#2`, ... Each build is green (success), red (failure) or yellow (unstable: it built, but tests failed).
- **Workspace:** the folder where Jenkins downloads your code for a build.
- **Pipeline:** the steps of a job written as code.
- **`Jenkinsfile`:** the file in **your repo** that holds that pipeline. The pipeline lives in Git, with history and review, like any other code.
- **Stage:** one named part of a pipeline, for example "Build" or "Test". Each stage shows as a box in the Jenkins page.
- **Step:** one command inside a stage, for example "run `./mvnw verify`".
- **Plugin:** an add-on. Almost everything in Jenkins is a plugin: Git support, pipelines, test reports.
- **Credential:** a secret (password, token, key) stored **inside** Jenkins, so it is never written in the `Jenkinsfile`.
- **Trigger:** what starts a build. **Webhook:** GitHub calls Jenkins ("new push!"). **Polling:** Jenkins asks GitHub every few minutes ("anything new?").
- **`JENKINS_HOME`:** the folder where Jenkins keeps everything: jobs, settings, build history, plugins. Inside the container it is `/var/jenkins_home`.

## Scope

- **In:**
  - Jenkins runs in Docker on the Mac, from its **own** compose file.
  - First setup: unlock, plugins, admin user.
  - A first "hello" pipeline typed in the Jenkins page, to learn the shape.
  - A `Jenkinsfile` in the repo that builds `ledger-service` and runs the unit tests.
  - Jenkins reads the repo from GitHub (with a read-only credential if the repo is private).
  - Builds start by **polling**.
  - The test report shows in Jenkins.
  - A red check: a broken test on a throwaway branch makes the build red.
  - Then a **multibranch** job: one job per branch, found on its own.
- **Out of scope (later tickets):**
  - **Integration tests with Testcontainers in Jenkins.** Jenkins would need to reach Docker (the `docker.sock` question). Its own ticket, after the first `*IT` test exists.
  - Webhooks (GitHub cannot reach your laptop; it would need a tunnel).
  - Reporting the green/red result back to GitHub on the pull request.
  - Extra agents, Nexus, deployment (CD), GitHub Actions.

## Where things live

- **Jenkins' compose file:** in the repo, in its own folder, for example `infra/jenkins/`. **Not** in `ledger-service/docker-compose.yml`. The app and the CI tool are different things with different lives: you stop and rebuild the app all the time, Jenkins should keep running.
- **`Jenkinsfile`:** at the **root** of the repo. Jenkins looks there by default. Our Maven project is one folder down (`ledger-service/`), so the pipeline must step into that folder before it runs Maven.
- **Jenkins' data:** in a **named Docker volume** for `/var/jenkins_home`. Not in the repo.

## Work for the developer

Do these in order. Each step ends with a small proof. Tick them as you go. Ask for the next hint level when you are stuck. The mentor teaches each command before you need it.

### Part A: Jenkins runs

1. [ ] **Branch.** Make a branch `NST-39` from `main` (after NST-9 is merged).
2. [ ] **Choose the image.** The official image is `jenkins/jenkins`, with tags like `lts-jdk21`. **LTS** = long-term support: the stable line, updated every few weeks. Never use `latest` (see hidden points).
   - **Question to answer before you write anything:** Jenkins itself runs on Java. Our build needs **Java 25**. Are these the same Java? Look at the image tags on Docker Hub: is there an LTS tag with JDK 25? If not, how does the build get Java 25? (The mentor explains the options when you reach this step: a small Dockerfile on top of the Jenkins image, or a Jenkins tool installer.)
3. [ ] **The compose file** for Jenkins, with:
   - the image (exact tag, not `latest`),
   - a container name,
   - a named volume for `/var/jenkins_home`,
   - the web port. The app already uses one port on your Mac; choose another one for Jenkins. Make the port reachable **only from your own Mac** (see hidden points).
   - a restart rule, so Jenkins comes back after Docker restarts.
4. [ ] **Start it** and watch the log until Jenkins says it is ready.
   *Proof:* the Jenkins page opens in the browser.
5. [ ] **Unlock Jenkins.** The first page asks for a one-time admin password. Jenkins writes it in two places: in the container log, and in a file under `/var/jenkins_home/secrets/`. Find it in **both** ways (practice for `docker logs` and `docker exec`).
6. [ ] **Plugins:** choose "Install suggested plugins". This gives you Git, Pipeline, Credentials and the test report (JUnit) plugins. Do not add others yet.
7. [ ] **Admin user** with your own password. Do not keep using the one-time password.
   *Proof:* you log in with your own user. Stop and start the container: your user is still there (this proves the volume works).

### Part B: the first pipeline, without Git

8. [ ] **A "hello" pipeline typed in the Jenkins page.** New Item → Pipeline. Write a pipeline with **two stages**, each with one `echo` step. No Git, no Maven. The goal is only to learn the shape of a declarative pipeline: `pipeline` → `agent` → `stages` → `stage` → `steps`.
   *Proof:* build `#1` is green, and the page shows two stage boxes. Open "Console Output" and find your two messages.
9. [ ] **Make it red on purpose:** change one step to a command that fails (for example `sh 'exit 1'`). Build again.
   *Proof:* build `#2` is red, and the console shows where it stopped. Read the end of the log, as with a stack trace.

### Part C: the real pipeline from the repo

10. [ ] **Access to GitHub.** Is the `nostro` repo public or private?
    - **Public:** Jenkins can read it without a secret. Skip to step 11.
    - **Private:** make a GitHub **fine-grained personal access token** with the smallest rights: only the `nostro` repo, **Contents: read-only**, and a short expiry (for example 30 days). Store it in Jenkins as a credential ("Username with password": your GitHub name + the token). Give it a clear ID, for example `github-nostro-read`.
    *Proof:* the token is in Jenkins, and it is **not** in any file, chat or commit.
11. [ ] **The `Jenkinsfile`** at the repo root, with these stages:
    - **Build and test:** inside `ledger-service/`, run the Maven wrapper with `clean verify`. Add Maven's **batch mode** flag (`-B`), so the log has no colours and no progress bars and stays readable.
    - **After the build, always:** publish the test results (the JUnit XML files that Surefire writes into `target/surefire-reports/`). "Always" means also when the build is red (see hidden points).
12. [ ] **A Pipeline job "from SCM"** (SCM = source control, here Git): New Item → Pipeline → Definition "Pipeline script from SCM", the repo URL, the credential if needed, branch `NST-39`, script path `Jenkinsfile`.
    *Proof:* the build is green, and the job page shows **Test Result** with 5 tests.
13. [ ] **Polling trigger:** Jenkins checks GitHub every 5 minutes. Jenkins uses cron syntax for this (five fields: minute, hour, day, month, weekday). Find out what the letter `H` means in that syntax.
    *Proof:* push a small change (for example a comment). A new build starts without you clicking anything.
14. [ ] **The red check:** on a **throwaway branch** (not `NST-39`, not `main`), change one expected value in a test so it fails. Point the job at that branch, or wait for Part D.
    *Proof:* the build is **yellow or red** (find out which, and why), and the Test Result page names the failing test and shows expected vs actual. Then delete the throwaway branch.

### Part D: one job per branch

15. [ ] **Multibranch Pipeline job:** New Item → Multibranch Pipeline. Point it at the repo. Jenkins finds every branch that has a `Jenkinsfile` and makes one job per branch. This is how real teams use Jenkins.
    *Proof:* you see a job for `NST-39` (and for any other branch with a `Jenkinsfile`). A new branch you push shows up on its own after the next scan.
16. [ ] **Delete the step-12 job.** The multibranch job replaces it.

### Part E: finish

17. [ ] **Format check in CI (small, but important).** Today the `fmt-maven-plugin` runs the goal `format`: it **changes** your files during the build. In CI that is wrong: CI must **check**, not fix. Find the plugin's goal that only checks, and make CI fail when code is not formatted. Decide with the mentor how (a separate stage, or a Maven setting).
    *Proof:* a branch with badly formatted code makes the build red, with a message that says which file.
18. [ ] **Write down how to start, stop and reset Jenkins** in the mentor's command list (section 5 of the mentor context), with what each command does.
19. [ ] **Commit** in topics with `NST-39:` messages (compose file, `Jenkinsfile`, format check). One pull request. Jenkins builds the pull request's branch itself: the first green build is the proof.

## Acceptance criteria

| ID | Given | When | Then |
|---|---|---|---|
| AC-N2.1 | Docker is running | You start Jenkins from its own compose file | The Jenkins page opens in the browser, only on your own Mac |
| AC-N2.2 | Jenkins was set up | You stop and start the container | Users, jobs and build history are still there |
| AC-N2.3 | A branch has a `Jenkinsfile` | You push a change | Within about 5 minutes a build starts on its own |
| AC-N2.4 | All tests pass | The build runs | It is green, and Test Result shows every test by name |
| AC-N2.5 | One test fails | The build runs | It is not green, and Test Result names the failing test with expected vs actual |
| AC-N2.6 | Code is not formatted | The build runs | It fails and names the file |
| AC-N2.7 | The repo is private | Jenkins reads it | It uses a read-only token stored as a Jenkins credential; no secret is in the repo or the `Jenkinsfile` |
| AC-N2.8 | A new branch with a `Jenkinsfile` is pushed | The multibranch job scans | A job for that branch appears without manual setup |

## Hidden points (the mentor raises each one at its step)

- **Never `latest`.** `latest` changes under you. One day `docker compose up` pulls a new Jenkins, a plugin breaks, and you don't know why. Pin an exact LTS tag, and update on purpose.
- **The Java that runs Jenkins is not the Java that builds your code.** Jenkins runs on its own Java. Your build needs Java 25. Mixing them up is a classic "works on my laptop, fails in CI" cause: the build compiles with the wrong Java version, or fails with "release version 25 not supported".
- **The volume is Jenkins' memory.** Without a volume for `/var/jenkins_home`, deleting the container deletes all jobs, users and history. `docker compose down` keeps a named volume. `docker compose down -v` **deletes** it. Know which one you type.
- **Bind the port to your Mac only.** A port written as just `host:container` is open to every device on your network (a café's Wi-Fi, an office network). Jenkins can run commands, so an open Jenkins is a remote shell for strangers. Writing `127.0.0.1` in front of the host port makes it reachable only from your own Mac. Exposed Jenkins servers are one of the most common real-world break-ins.
- **Secrets never go in the `Jenkinsfile`.** It's in Git, so everyone with repo access, and the whole history, sees it forever. Use Jenkins credentials. Jenkins also hides credential values in the console log (`****`), but only if they come from a credential.
- **Smallest rights for the token.** Read-only, one repo, short expiry. If it leaks, the damage is small and ends soon.
- **Publish test results "always", not only on success.** If the report step runs only after a green build, you lose the report exactly when you need it: when a test fails.
- **Yellow vs red.** Jenkins marks a build **unstable** (yellow) when it built but tests failed, and **failed** (red) when the build itself broke. With `mvn verify`, a failing test usually stops Maven and makes it red. Look at which one you get and why.
- **The workspace is not always clean.** Jenkins may reuse the workspace folder of an old build. That is why the pipeline runs `clean` first. Remember the stale compile error in NST-9 that only `clean` showed.
- **The Maven cache.** Maven downloads all libraries the first time (slow). It keeps them in `~/.m2`. Inside the Jenkins container that folder is under `JENKINS_HOME`, so it lives in the volume and later builds are fast. Without the volume, every build downloads everything again.
- **`H` in the polling schedule.** `H` means "a fixed but spread-out minute chosen by Jenkins". With many jobs, `H` stops them all hitting GitHub at the same second.
- **Builds on the controller.** Jenkins' own advice is to run builds on agents, not on the controller, because a build can read the controller's files (including secrets). For a local learning setup the built-in node is fine. In a bank it is not. Know the reason; it is an interview question.
- **CI checks, it does not fix.** A CI build that reformats code hides the problem instead of showing it. That's why step 17 exists.
- **Updates.** Jenkins and its plugins get security fixes often. Update the image tag and the plugins on purpose, about once a month, and read what changed.

## Commands you will learn here (one at a time, when the step needs it)

- Starting and stopping a compose file that is not in the current folder, or not named `docker-compose.yml`.
- Reading a container's log, and following it live.
- Running a command inside a running container (to read the password file).
- Listing and deleting Docker volumes.
- `git push` of a new branch, and deleting a branch locally and on GitHub.

## Proof (what the mentor looks at)

1. The Jenkins page in the browser, and the port written in the compose file.
2. Build `#1` and `#2` of the hello pipeline (green and red), with their stage boxes.
3. The real pipeline: a green build with Test Result showing the 5 `AccountServiceTest` tests.
4. The red check: the failing test's name and expected vs actual, in Jenkins.
5. The multibranch job with at least one branch.
6. The failing format check.
7. `git log --oneline` of the `NST-39` commits.

## Notes for the developer

- Hints, no ready code. The mentor gives the next hint level when you ask.
- Jenkins has a built-in helper for pipeline syntax: in a Pipeline job, the link **"Pipeline Syntax"** opens a form that writes one step for you. Use it to learn, then read what it wrote.
- If something fails, read the console output from the **bottom** up, the same as a stack trace.
- Company laptop: check that running a CI server is allowed by your company's rules.
- Next tickets after this one (not written yet): Jenkins runs the integration tests (Testcontainers, the `docker.sock` question); then GitHub Actions for the same pipeline, to compare the two tools.
