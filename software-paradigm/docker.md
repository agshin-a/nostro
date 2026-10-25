# Docker

## 1. The problem Docker solves

Your jar runs on your Mac because your Mac has Java 25. A server may have no Java, or another version. A **Docker image** packs the program together with everything it needs (Linux files, Java, the jar), so it runs the same everywhere. The server needs only Docker.

## 2. Image vs container *(2026-10-25)*

- **Image**: the packaged, read-only program (`postgres:17`, `ledger-service`).
- **Container**: an image that is running. One image can run as many containers. Deleting a container never deletes the image.

```
IMAGE (read-only, stored on disk)
   |  docker run
   v
CONTAINER = image layers + a thin WRITABLE layer on top
```

## 3. Layers *(2026-10-25)*

An image is a stack of layers; each Dockerfile instruction adds one.

```
layer 4: your jar            -> /app/app.jar
layer 3: folder /app
layer 2: Java 25
layer 1: small Linux
```

- Docker caches layers: a rebuild reuses every layer above which nothing changed.
- **Identical layers are stored once**, however many images use them.

**Example, 8 services, JDK base image 400 MB, jar 9 MB each:**

| Setup | Disk |
|---|---|
| 8 different base images | 8 × 400 + 8 × 9 = **3,272 MB** |
| all 8 `FROM` the same image | 400 + 8 × 9 = **472 MB** (saves 2,800 MB, about 86%) |

```
service 1 --\
service 2 ---\
...            >--> Java layer (400 MB), stored ONCE
service 8 ---/
each service  -> its own jar (9 MB)
```

Without a shared base: more disk per server, slow pulls, and a Java security fix must be rolled out 8 different ways. **Rule: one agreed base image for all services.**

## 4. Dockerfile *(2026-10-25)*

A **Dockerfile** is the recipe `docker build` follows to make an image. Our file is `ledger-service/Dockerfile`.

```
Dockerfile (text)
     |  docker build -t ledger-service .
     v
IMAGE ledger-service
     |  docker run
     v
CONTAINER
```

The 5 instructions:

| Instruction | Meaning |
|---|---|
| `FROM <image>:<tag>` | Starting image. Always first. `eclipse-temurin:25-jdk` = Linux + Java 25. |
| `WORKDIR <folder>` | Folder **inside the image** that following instructions use. Created if missing. Takes a **folder**, never a file name. |
| `COPY <from> <to>` | Copies a file from the build context (the `.` in `docker build ... .`) into the image. Docker cannot see files outside the context. |
| `EXPOSE <port>` | Documentation only. Does **not** publish the port (that is `ports:` in Compose or `-p`). |
| `ENTRYPOINT ["java","-jar","app.jar"]` | The command run on start (exec form: each word is one list item). The container lives as long as this process. |

**Only the last `ENTRYPOINT` counts.** IntelliJ's template added `ENTRYPOINT ["top","-b"]`; left in, the container would run `top` and never start Java.

Paths inside the image:

```
/                 root (top of the filesystem)
 ├─ usr/ ...      Java is here (from FROM)
 └─ app/          created by WORKDIR
     └─ app.jar   put here by COPY
```

- A path starting with `/` is **absolute** (from the root). Without `/` it is **relative** to the current folder: after `WORKDIR /app`, `app.jar` means `/app/app.jar`.
- The three lines must agree: `WORKDIR` (folder), `COPY` destination (file in it), `ENTRYPOINT` (that file).

Our file (final, reviewed):

```dockerfile
FROM eclipse-temurin:25-jdk
WORKDIR /app
COPY /target/ledger-service-1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Trap: Docker does not build your code

`COPY` copies the jar that is in `target/` **right now**. Two separate steps:

```
Step 1: ./mvnw package         Step 2: docker build
 source code -> target/*.jar    COPY jar into the image
 (Maven)                        (Docker)
```

- No `./mvnw package` first → **error** (file missing) or, worse, the **old jar** is shipped with no warning.
- Always in order: `./mvnw package`, then `docker build`.

### Why Maven is not in the Dockerfile

Maven is a build tool: it runs once on the Mac (or CI) and makes the jar. The container only runs the jar, so it needs Java, not Maven. Later a **multi-stage Dockerfile** can build inside Docker: stage 1 (JDK + Maven) builds the jar, stage 2 (JRE) receives only the jar. Maven is used but not left in the final image.

## 5. JDK or JRE *(2026-10-25)*

| | JDK | JRE |
|---|---|---|
| Contains | compiler + tools + runtime | runtime only |
| Size | ~400 MB | ~200 MB |

- Where the container runs (Oracle Cloud or any server) does **not** change the answer: the image carries its own Java.
- JRE is better for production: smaller, faster pulls, fewer tools for an attacker, and nothing compiles inside the container.
- Switching is one word: `25-jdk` → `25-jre`.
- **Decision for Nostro:** keep `-jdk` while learning; switch to `-jre` before the first real deploy.

How commercial teams do it (general industry practice, not a checked source):

| Approach | Notes |
|---|---|
| Multi-stage: JDK builds, JRE runs | most common |
| JRE image + jar built by CI | very common |
| Distroless / `jlink` custom runtime | smallest, security-focused teams, banks |
| Buildpacks / Jib | build the image without a Dockerfile |
| JDK kept in production | on purpose, for `jstack`, `jcmd`, heap dumps |

## 6. Looking inside an image on the Mac *(2026-10-25)*

Images live inside Docker Desktop's hidden Linux VM; there is no file to open in Finder.

| Want | Command |
|---|---|
| List images and sizes | `docker images` |
| Layers and sizes | `docker history ledger-service` |
| Metadata (entrypoint, ports, layers) | `docker image inspect ledger-service` |
| Files inside | `docker run --rm -it --entrypoint sh ledger-service`, then `ls /app` |
| Layers as files on the Mac | `docker save -o ledger.tar ledger-service`, then `tar -tf ledger.tar` |

`--entrypoint sh` replaces `java -jar` with a shell so the container stays open; `--rm` deletes it afterwards. Optional free tool: `dive` (`brew install dive`).

## 7. Volumes: why a deleted container loses its data *(2026-10-25)*

A container writes into its own thin layer, which is deleted with the container. A **volume** is a folder Docker keeps outside the container and mounts into it (Postgres: `/var/lib/postgresql/data`).

```
container deleted:   thin layer GONE      volume STAYS
```

- `docker compose down` keeps volumes. `down -v` deletes them (an empty database, not "zero rows").
- Open explain-back: why a wrong volume path (`.../dat`) loses the data silently.

## 8. Compose *(2026-10-25)*

**Compose** is a file (`compose.yaml`; `docker-compose.yml` still works, we keep it) describing which containers to run. `docker compose up` starts them all; `docker compose config` checks the file.

Our `ledger-service/docker-compose.yml`: `postgres:17`, `POSTGRES_DB/USER/PASSWORD`, `5432:5432`, volume `postgres_data:/var/lib/postgresql/data` declared at the bottom. Throwaway password; real handling comes at the OpenBao stage.

### Postgres environment variables

`POSTGRES_PASSWORD` (required), `POSTGRES_USER` (default `postgres`), `POSTGRES_DB`. Read **only on the first start** with an empty data folder. With an existing volume, changing them does nothing (the password lives in the data files). Change it with `ALTER USER`, or `down -v` in dev. Source: hub.docker.com/_/postgres.

## 9. Ports `HOST:CONTAINER` *(2026-10-25)*

```
Mac                         container
localhost:5433  ---->  5432 (Postgres, fixed)
   left (you choose)      right
```

The app on the Mac uses `localhost:<left>`. If something on the Mac already holds 5432, pick another left number. Source: docs.docker.com → "Published ports".

## 10. Who reaches whom *(2026-10-25)*

Compose puts all services of one file on a private network, so no `networks:` block is needed.

| From | Address |
|---|---|
| Outside (Postman, IntelliJ, pgAdmin on the Mac) | `localhost:<left number>`, needs a published port |
| Container to container | `<service name>:<right number>`, no mapping needed |

`localhost` inside a container means **that container**, never the Mac and never another container. The same app needs `localhost:5433` on the Mac and `postgres:5432` in Compose, so keep the URL in configuration. Source: docs.docker.com → Compose → "Networking in Compose".
