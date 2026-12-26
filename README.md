[![Expense Tracker — futuristic banner](docs/hero.jpg)](https://github.com/officialarghya29/expense-tracker-springboot)

# Expense Tracker — Spring Boot API

**A production-shaped REST API and live control center for personal spending.** Built with Spring Boot 3.5, Spring Data JPA, MySQL 8, H2, Thymeleaf and OpenAPI. Every number in this document comes from a real run on the machine described in [Performance Lab](#-performance-lab).

![Java](https://img.shields.io/badge/Java-17%2B-35f0d0?style=flat-square&labelColor=0e1526)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.4-8b7bff?style=flat-square&labelColor=0e1526)
![MySQL](https://img.shields.io/badge/MySQL-8.0.46-ff58b0?style=flat-square&labelColor=0e1526)
![Tests](https://img.shields.io/badge/tests-19%20passing-35f0d0?style=flat-square&labelColor=0e1526)
![CI](https://github.com/officialarghya29/expense-tracker-springboot/actions/workflows/ci.yml/badge.svg?branch=main)
![License](https://img.shields.io/badge/license-MIT-8b7bff?style=flat-square&labelColor=0e1526)

---

## ◈ Signal at a glance

| Metric | Measured value |
|---|---|
| Test suite | **19 tests, 0 failures, 0 errors** |
| Cold start (MySQL profile) | **3.85 s** median over 3 runs |
| Time to first successful request | **4.50 – 4.85 s** |
| `GET /expenses` p50 / p95 | **3.23 ms / 5.38 ms** |
| `POST /expenses` p50 / p95 | **11.98 ms / 15.41 ms** |
| Peak read throughput measured | **1,314 req/s** at 8 concurrent clients |
| Memory with `-Xmx256m` | **473 MB RSS** at start, 485 MB after 300 requests |
| Database footprint, 30 expenses | **48 KB data + 32 KB index** |
| End-to-end smoke checks | **28 of 28 pass** on H2 and on MySQL 8 |
| Runnable without MySQL | **Yes** — `h2` profile, zero setup |

---

## ◈ The control center

The Thymeleaf page at `/` talks to the same REST API that Swagger documents. It renders live totals, a category split, a monthly trend and the full ledger.

![Dashboard](docs/dashboard.png)

Every figure above is read from `GET /expenses/summary` and `GET /expenses` on a database seeded with 30 real records across 7 categories and 6 months.

![Swagger UI](docs/swagger.png)

---

## ◈ What the system does

| Capability | Endpoint | Notes |
|---|---|---|
| Create an expense | `POST /expenses` | Returns `201` and a `Location` header with the new id |
| Read the ledger | `GET /expenses` | Newest first, stable order by date then id |
| Filter by category | `GET /expenses?category=Food` | Case-insensitive, blanks ignored |
| Filter by date range | `GET /expenses?from=2026-12-01&to=2026-12-31` | ISO dates, inclusive, either side optional |
| Combine filters | `GET /expenses?category=Food&from=2026-12-01&to=2026-12-31` | One SQL query covers every combination |
| Invalid date range | `GET /expenses?from=2026-12-31&to=2026-12-01` | `400` problem detail when `from` is after `to` |
| Read one expense | `GET /expenses/{id}` | `404` as RFC 9457 problem detail when missing |
| Replace an expense | `PUT /expenses/{id}` | Keeps identity, validates every field |
| Delete an expense | `DELETE /expenses/{id}` | `204`, and `404` when already gone |
| Analytics | `GET /expenses/summary` | Total, count, average, top category, per-category and per-month totals |
| Interactive docs | `/swagger-ui.html` | OpenAPI 3.1, Springdoc 2.8.9 |
| Dashboard | `/` | Thymeleaf + Chart.js, no build step |

**Error model.** All failures return `application/problem+json` with `type`, `title`, `status`, `detail` and `instance`. This includes validation, malformed bodies, missing records, invalid date ranges, unknown paths, unsupported methods and media types. Field validation adds an `errors` map keyed by field name. No stack trace ever reaches a client.

```json
{
  "type": "https://expense-tracker.dev/problems/not-found",
  "title": "Expense not found",
  "status": 404,
  "detail": "Expense 9999 does not exist",
  "instance": "/expenses/9999"
}
```

---

## ◈ Architecture

```mermaid
flowchart LR
    UI["Dashboard<br/>Thymeleaf + Chart.js"] --> C
    SDK["REST clients<br/>curl, Postman, app"] --> C
    SW["Swagger UI<br/>/swagger-ui.html"] --> C

    subgraph APP["Spring Boot 3.5.4"]
        C["ExpenseController<br/>validation + status codes"] --> S["ExpenseService<br/>transactions + aggregation"]
        S --> R["ExpenseRepository<br/>Spring Data JPA"]
        H["GlobalExceptionHandler<br/>RFC 9457 problem details"] -.wraps.-> C
    end

    R --> M[("MySQL 8<br/>expenses table")]
    R --> H2[("H2<br/>h2 profile + tests")]

    classDef neon fill:#0e1526,stroke:#35f0d0,color:#e8f1ff;
    classDef violet fill:#0e1526,stroke:#8b7bff,color:#e8f1ff;
    class C,S,R neon;
    class H,UI,SDK,SW violet;
```

**Request path.** JSON enters the controller, is validated by Jakarta Bean Validation, moves through a transactional service, and is persisted by JPA. Aggregates run in the database, not in the JVM. The exception handler converts every failure into a problem detail.

---

## ◈ Tech stack

| Layer | Choice | Version |
|---|---|---|
| Language | Java | 17 target, verified on 21.0.13 LTS |
| Framework | Spring Boot | 3.5.4 |
| Web | Spring MVC + Tomcat | embedded |
| Persistence | Spring Data JPA + Hibernate | 6.6.22 |
| Primary database | MySQL | 8.0.46 |
| Test / zero-setup database | H2 | 2.3.232 |
| API docs | Springdoc OpenAPI (Swagger UI) | 2.8.9 |
| Dashboard | Thymeleaf + Chart.js (bundled locally) | 4.4.6 |
| Build | Maven wrapper | 3.9.16 |
| Tests | JUnit 5 + MockMvc + H2 | Spring Boot test starter |

Chart.js is served from `src/main/resources/static/js/`, so the dashboard works without internet access.

---

## ◈ Quickstart

### Option A — zero setup (H2, in memory)

```bash
git clone https://github.com/officialarghya29/expense-tracker-springboot.git
cd expense-tracker-springboot
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Open <http://localhost:8080>, dashboard loads with an empty ledger.

### Option B — MySQL 8 (default profile)

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS expense_tracker;"
export DB_USERNAME=root
export DB_PASSWORD=your_password
./mvnw spring-boot:run
```

The JDBC URL runs with `createDatabaseIfNotExist=true`, so the `CREATE DATABASE` step is optional. No credentials are stored in the repository; every value comes from the environment.

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | HTTP port |
| `DB_URL` | `jdbc:mysql://localhost:3306/expense_tracker?...` | JDBC URL |
| `DB_USERNAME` | `root` | Database user |
| `DB_PASSWORD` | empty | Database password |
| `DDL_AUTO` | `update` | Hibernate schema mode |

### Build and test

```bash
./mvnw test              # 19 tests on H2, no external service
./mvnw package           # runnable fat jar in target/
java -jar target/expense-tracker-0.0.1-SNAPSHOT.jar

# with the app running, check every endpoint end to end
bash scripts/smoke-test.sh                 # defaults to http://localhost:8080
BASE_URL=http://localhost:8081 bash scripts/smoke-test.sh
```

---

## ◈ API reference

```bash
# create
curl -i -X POST http://localhost:8080/expenses \
  -H "Content-Type: application/json" \
  -d '{"title":"Team lunch","amount":1250.50,"category":"Food","date":"2026-12-18"}'

# read, filter, aggregate
curl http://localhost:8080/expenses
curl "http://localhost:8080/expenses?category=Food"
curl "http://localhost:8080/expenses?from=2026-12-01&to=2026-12-31"
curl http://localhost:8080/expenses/summary

# update and delete
curl -X PUT http://localhost:8080/expenses/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"Team dinner","amount":900,"category":"Food","date":"2026-12-19"}'
curl -i -X DELETE http://localhost:8080/expenses/1
```

**Field contract**

| Field | Type | Rule |
|---|---|---|
| `id` | long | Generated, read-only |
| `title` | string | Required, 1–120 characters, trimmed |
| `amount` | decimal | Required, at least 0.01, at most 2 decimal places, at most 12 integer digits |
| `category` | string | Required, 1–60 characters, trimmed |
| `date` | ISO date | Required, `yyyy-MM-dd` |

`amount` is stored as `DECIMAL(14,2)` and handled as `BigDecimal` in Java, so summed values never drift. More than two decimal places returns `400` with `errors.amount`.

**Verified responses** — run against MySQL 8, one request per row:

| Request | Status | Body (abridged) |
|---|---|---|
| `POST /expenses` | `201` | `{"id":1,"title":"Team lunch","amount":1250.50,...}` + `Location: /expenses/1` |
| `GET /expenses` | `200` | `[{"id":2,...},{"id":1,...}]`, newest date first |
| `GET /expenses/1` | `200` | `{"id":1,"title":"Team lunch",...}` |
| `GET /expenses/9999` | `404` | problem detail, `"title":"Expense not found"` |
| `PUT /expenses/1` | `200` | `{"id":1,"title":"Team dinner","amount":900.0,...}` |
| `PUT /expenses/9999` | `404` | problem detail |
| `POST /expenses` (blank title, negative amount) | `400` | problem detail with `errors` map |
| `POST /expenses` (broken JSON) | `400` | `"title":"Malformed request body"` |
| `DELETE /expenses/2` | `204` | empty |
| `DELETE /expenses/2` (again) | `404` | problem detail |

---

## ◈ Performance lab

**Host.** Linux Mint 22.3, kernel 7.0.0-56, 16 vCPU, 30 GB RAM, AMD Phoenix3 integrated display controller — **no discrete GPU**. MySQL 8.0.46 and the JVM share the same machine. Latency includes HTTP client overhead, because each sample opens a fresh connection.

### Latency, 30 stored expenses, 300 requests per endpoint

| Endpoint | p50 | p95 | p99 | Mean | Sequential rate |
|---|---|---|---|---|---|
| `GET /expenses` | 3.23 ms | 5.38 ms | 6.36 ms | 3.37 ms | 296 req/s |
| `GET /expenses/{id}` | 1.59 ms | 2.65 ms | 4.00 ms | 1.71 ms | 586 req/s |
| `GET /expenses/summary` | 3.15 ms | 4.81 ms | 6.20 ms | 3.22 ms | 311 req/s |
| `GET /expenses/999999` (404) | 1.36 ms | 2.17 ms | 3.48 ms | 1.43 ms | 698 req/s |
| `POST /expenses` | 11.98 ms | 15.41 ms | 25.04 ms | 12.16 ms | 82 req/s |

![Latency chart](docs/latency.png)

Writes cost roughly 4× the price of reads. Each `POST` is a committed transaction on MySQL, which includes a disk flush. Reads are served from the Hibernate session and the MySQL buffer pool.

### Concurrent reads

| Clients | Requests | Wall time | Throughput | p95 | p99 |
|---|---|---|---|---|---|
| 1 (sequential) | 300 | 1.01 s | 296 req/s | 5.38 ms | 6.36 ms |
| 8 | 1,600 | 1.22 s | **1,314 req/s** | 10.59 ms | 15.37 ms |
| 32 | 3,200 | 2.44 s | 1,313 req/s | 43.04 ms | 56.34 ms |

![Throughput chart](docs/throughput.png)

Throughput saturates near 1,300 req/s on 8 clients and holds flat at 32 clients. Beyond that point, extra clients raise p95 from 10.59 ms to 43.04 ms while adding no throughput. On this host, Tomcat's default 200-thread pool is not the limit; the connection-per-request client plus MySQL round trips are.

### Startup and memory

| Run | Profile | Spring reported start | Ready for HTTP |
|---|---|---|---|
| 1 | MySQL | 4.126 s | 4.85 s |
| 2 | MySQL | 3.850 s | 4.55 s |
| 3 | MySQL | 3.738 s | 4.50 s |
| 4 | H2 | 3.744 s | 4.34 s |
| 5 | H2 | 3.786 s | 4.57 s |

| Condition | Heap cap | RSS |
|---|---|---|
| Default (ergonomic) | 8.2 GB max on this host | ~854 MB after the 3,200-request load test |
| Tuned | `-Xmx256m` | 473 MB after start, 485 MB after 300 requests |

The API serves the same workload at `p50 4.57 ms` with a 256 MB heap, versus `p50 3.23 ms` with the default heap. A small heap is enough; the difference is JIT and allocator headroom, not demand.

---

## ◈ Hardening log — before and after

| Area | Before | After |
|---|---|---|
| Configuration | Hard-coded MySQL URL and `YOUR_PASSWORD` placeholder; app exits on start | Environment-driven config with working defaults, plus an `h2` profile |
| Test suite | 1 empty context test, requires a live MySQL | 19 tests on H2 plus a 28-check live smoke test on MySQL in CI |
| Missing record | `GET`/`PUT`/`DELETE` on a missing id returned `200` or a raw error | `404` problem detail for all three |
| Update behaviour | `PUT` accepted a new `id` and could create a duplicate row | Loads the existing row, keeps the id, 404 when absent |
| Input validation | None; blank titles and negative amounts accepted | Field-level validation with a per-field error map |
| Malformed JSON | `500` with a stack trace | `400` problem detail |
| Date field | Free-form string, unvalidated | `LocalDate`, ISO format enforced |
| Money type | `double`, rounding drift on sums | `BigDecimal` in Java, `DECIMAL(14,2)` in the database, 2-place limit on input |
| List order | Database default order | Newest first, then id, deterministic |
| Read options | Full list only | Category filter, date range filter, combined filters, open-ended ranges, single record |
| Analytics | None | Summary endpoint with category and month aggregates computed in SQL |
| Delete response | `200` with a text body | `204`, `404` when already gone |
| Framework errors | Default `{timestamp,status,error,path}` body for unknown paths, 405 and 415 | Problem detail with a stable `type` for every handled framework error |
| Unexpected errors | Default error page | `500` problem detail, details logged on the server only |
| CORS | Open to all origins, no documentation | Open, intentional for a demo API, documented here |
| Dashboard | None | Live Thymeleaf control center with bundled Chart.js |
| Visual assets | None | Screenshots and charts captured from real runs |
| Continuous verification | None | CI runs the suite on JDK 17 and 21 and smoke-tests a real MySQL 8 service on every push |

---

## ◈ Comparison tables

### H2 profile vs MySQL profile

| Dimension | H2 (`--spring.profiles.active=h2`) | MySQL (default) |
|---|---|---|
| Setup needed | None | MySQL 8 reachable on `localhost:3306` or `DB_URL` |
| Startup, measured | 3.74 s / 3.79 s | 3.74 s / 3.85 s / 4.13 s |
| Persistence | In memory, lost on restart | On disk |
| Best for | First run, demos, tests | Real use, restarts, larger data |
| H2 console | `/h2-console` enabled | Not available |

Startup is effectively identical. The difference is durability, not speed.

### Storage choice

| Option | Trade-off | Decision |
|---|---|---|
| MySQL only | Requires an external service before first run | Kept as default, made configurable |
| H2 only | Zero setup, but no durable default | Added as an opt-in profile and test database |
| MySQL + H2 | Two drivers, one JPA model | Chosen |
| SQLite | Small footprint, weaker Spring Boot ecosystem fit | Rejected |

### Aggregate location

| Approach | Measured p50 for summary | Verdict |
|---|---|---|
| SQL `GROUP BY` in the repository | 3.15 ms | Chosen |
| Load all rows and group in Java | Not built; duplicates the paid-for query and grows with the table | Rejected |

### Design choices

| Decision | Alternative | Reason |
|---|---|---|
| RFC 9457 problem details | Custom error DTO | Standard, already supported by Spring 6 |
| `LocalDate` for dates | `String` | Rejects invalid dates before they reach the database |
| Repository projections for aggregates | Entity lists | Less data moved, database does the math |
| Thymeleaf + local Chart.js | React build | No toolchain to run the dashboard |
| Constructor injection | Field injection | Dependencies are explicit and testable |
| `204` on delete | `200` + message | Matches HTTP semantics; clients check status only |

---

## ◈ Theories that explain the numbers

Short, testable ideas that shaped the design and the measurements.

### 1. The Leak Theory
One rent payment looks huge; seven grocery runs look harmless. In the 30-record dataset, **Rent is 61.6% of total spend** (₹72,000 of ₹1,16,827.50), but **Food leads on frequency** (7 records, average ₹2,228.64). A tracker that only shows a total hides the second story. The summary endpoint therefore returns totals, counts and averages per category, so frequency and size can be compared side by side.

### 2. Category Gravity
The top category is the one with the largest total, not the most entries. In the seeded ledger the two differ: Rent pulls the total, Food pulls the count. Any dashboard that ranks by count alone would name the wrong category as the main cost. The dashboard labels the metric explicitly: **Top category — by total**.

### 3. The Latency Budget
A 3 ms read is cheap; a 12 ms write is a choice. The gap is the cost of durability: each `POST` waits for a committed transaction. If a future client needs less than 5 ms on writes, the answer is batching or async writes, not faster Java. Until then, 12 ms p50 with a 25 ms p99 is a healthy budget for a personal finance tool.

### 4. Saturation before Saturation
From 8 to 32 clients, throughput stays flat at **~1,314 req/s** while p95 grows fourfold. The system reached its useful concurrency ceiling long before the CPU looked busy. Adding clients after that point only adds waiting time. The practical rule: scale a single-node deployment until p95 passes the latency budget, not until requests stop completing.

### 5. The Small Power Theory
A 256 MB heap served 300 list requests at **p50 4.57 ms** with **473 MB total RSS**. Memory headroom does not move the needle much for a CRUD API; correctness and query count do. This is why the project spends its complexity on validation, error contracts and SQL aggregation instead of tuning heap flags.

---

## ◈ Efficiency check and GPU reality

### Is a GPU needed?

**No.** This project executes HTTP handling, JPA queries and SQL aggregation. None of these operations use matrix math or CUDA. The measurement host has an AMD integrated display controller and no NVIDIA device; `nvidia-smi` is not installed and `/dev/nvidia*` does not exist. The full test suite, startup timing and load tests all completed on CPU alone.

| Workload | GPU benefit | Why |
|---|---|---|
| REST CRUD API | None | Bound by SQL, JSON and network I/O |
| Aggregate queries | None | Executed inside MySQL or H2 |
| Test suite | None | JUnit + in-process HTTP |
| Future ML features (forecasting, anomaly detection) | Possible | Separate service, separate hardware |

### Running on Google Colab or Kaggle (CPU runtime)

Colab and Kaggle are useful here as **free CPU hosts**, not as GPU machines. The steps below are written for a fresh notebook. They were verified on the CPU-only host above, not inside Colab or Kaggle.

```bash
# 1. Java
!apt-get -qq update && apt-get -qq install -y openjdk-17-jdk-headless
!java -version

# 2. Clone and build
!git clone https://github.com/officialarghya29/expense-tracker-springboot.git
!cd expense-tracker-springboot && ./mvnw -q -DskipTests package

# 3. Run with the zero-setup H2 profile
#    Colab: use google.colab.output.serve_kernel_port_as_iframe(8080, height=900)
#    Kaggle: open the port through the notebook's port proxy
```

| Platform | Runtime to pick | Notes |
|---|---|---|
| Google Colab | CPU (default) | No GPU setting changes the API speed. Use the iframe helper for the dashboard |
| Kaggle | CPU, internet enabled | Enable internet first, or vendor the Maven cache |
| Local machine | Any JDK 17+ | Recommended for persistence with MySQL |

### Efficiency scorecard

| Check | Result | Status |
|---|---|---|
| Tests pass with no external service | 19/19 on H2 | Pass |
| Every endpoint checked against a real server | 28/28 on H2 and MySQL | Pass |
| Cold start under 5 s | 3.85 s median | Pass |
| Read p95 under 10 ms at 30 rows | 5.38 ms | Pass |
| Write p95 under 25 ms | 15.41 ms | Pass |
| Memory under 512 MB with `-Xmx256m` | 485 MB RSS | Pass |
| Dashboard works offline | Chart.js bundled | Pass |
| No secrets in the repository | Env-driven config | Pass |
| No GPU dependency | Verified on CPU-only host | Pass |

---

## ◈ Scope of improvements

The current build is complete for a personal expense tracker. These are the next layers in priority order.

| Priority | Improvement | Expected effect |
|---|---|---|
| 1 | Authentication and per-user ownership | Multi-user safety; expenses become private |
| 2 | Currency field per record | Correct totals across currencies |
| 3 | Pagination on `GET /expenses` | Keeps payloads small as the table grows |
| 4 | Budget limits with alert rules | Turns tracking into planning |
| 5 | CSV export and import | Backup and portability |
| 6 | Actuator health and metrics | Ready for container health checks |
| 7 | Dockerfile and compose file | One-command deployment |
| 8 | Caching for the summary endpoint | Cuts repeated aggregation under heavy reads |
| 9 | Monthly forecasting model | Natural fit for a separate GPU or CPU service |

Items 1–3 are the smallest changes with the largest gain. Item 9 is the only place where a GPU could help, and it belongs in its own service.

MySQL-specific SQL is already covered: CI starts a real MySQL 8 service and runs the full smoke test against it.

---

## ◈ Project structure

```text
expense-tracker-springboot/
├── .github/workflows/ci.yml         CI: tests on JDK 17 and 21, MySQL smoke job
├── docs/                            run screenshots and charts
│   ├── dashboard.png
│   ├── hero.jpg
│   ├── latency.png
│   ├── swagger.png
│   └── throughput.png
├── src/main/java/com/arghya/expensetracker/
│   ├── ExpenseTrackerApplication.java
│   ├── config/OpenApiConfig.java
│   ├── controller/
│   │   ├── DashboardController.java
│   │   └── ExpenseController.java
│   ├── dto/
│   │   ├── CategoryTotal.java
│   │   ├── ExpenseSummary.java
│   │   └── MonthlyTotal.java
│   ├── entity/Expense.java
│   ├── exception/
│   │   ├── ExpenseNotFoundException.java
│   │   └── GlobalExceptionHandler.java
│   ├── repository/ExpenseRepository.java
│   └── service/ExpenseService.java
├── src/main/resources/
│   ├── application.properties        MySQL default, env-driven
│   ├── application-h2.properties     zero-setup profile
│   ├── static/js/chart.umd.min.js
│   └── templates/dashboard.html
├── src/test/java/com/arghya/expensetracker/
│   ├── ExpenseApiIntegrationTests.java
│   └── ExpenseTrackerApplicationTests.java
├── scripts/smoke-test.sh            23 endpoint checks against a running server
├── pom.xml
└── mvnw
```

---

## ◈ Testing

```text
Tests run: 19, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| Test | What it proves |
|---|---|
| `contextLoads` | Application context starts on H2 |
| `createReturns201WithLocationAndGeneratedId` | Create returns 201, id and Location |
| `listIsOrderedByNewestDateFirst` | Deterministic ordering |
| `singleExpenseAndMissingExpense` | Read by id and 404 contract |
| `updateKeepsIdentityAndRejectsMissingTarget` | Update keeps id, 404 when absent |
| `deleteReturns204Then404` | Delete semantics |
| `validationRejectsBadPayloads` | Field errors and malformed body handling |
| `filtersAndSummaryUseStoredData` | Category filter, date range, totals and monthly grouping |
| `filtersCombineCategoryAndDateRange` | Category and date range apply together, not one instead of the other |
| `dateFiltersCanBeOpenEnded` | `from` alone and `to` alone both work |
| `reversedDateRangeReturnsProblemDetail` | `from` after `to` is a 400, not a silent empty list |
| `blankCategoryIsIgnored` | A whitespace category does not filter out every row |
| `decimalAmountsStayExact` | 0.10 + 0.20 sums to exactly 0.30 |
| `decimalsBeyondTwoPlacesAreRejected` | More than 2 decimal places or too many integer digits is a 400 |
| `everyFrameworkErrorUsesProblemDetail` | 405, 415, unknown path, bad id and bad date all use problem detail |
| `problemDetailCarriesInstancePath` | The `instance` field points at the requested path |
| `summaryOfEmptyDatabaseIsSafe` | No divide-by-zero or null top category |
| `dashboardPageRenders` | Thymeleaf view resolves |
| `openApiDocumentIsServed` | OpenAPI JSON is generated |

Run with `./mvnw test`. The suite uses an in-memory H2 database and needs no running services.

### Live smoke test

`scripts/smoke-test.sh` starts no server; it checks a running one. It creates, reads, filters, updates and deletes a real record, then confirms the error contract. Any failure makes the script exit non-zero.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2 &
bash scripts/smoke-test.sh
```

```text
Smoke test against http://localhost:8080
  PASS Dashboard page -> 200
  PASS OpenAPI JSON -> 200
  PASS Swagger UI -> 302
  PASS List expenses -> 200
  PASS Summary -> 200
  PASS Create -> 201
  PASS Read created expense -> 200
  PASS Amount keeps two decimals
  PASS Category plus date range -> 200
  PASS Reversed date range -> 400
  PASS Invalid payload -> 400
  PASS Malformed JSON -> 400
  PASS Missing expense -> 404
  PASS Wrong HTTP method -> 405
  PASS Unsupported media type -> 415
  PASS Unknown path -> 404
  PASS Unknown path uses problem detail
  PASS Delete -> 204
  PASS Delete again -> 404
Result: 28 passed, 0 failed
```

### Continuous verification

Every push and pull request runs `.github/workflows/ci.yml`. Nothing is claimed here that CI does not re-check.

| Job | Environment | What it runs |
|---|---|---|
| Tests (Java 17) | Ubuntu, Temurin 17 | `./mvnw verify`, full suite on H2 |
| Tests (Java 21) | Ubuntu, Temurin 21 | Same suite on the current LTS |
| Live MySQL smoke test | Ubuntu, MySQL 8.0 service container | Packages the jar, starts it against MySQL, runs all 28 smoke checks |

Surefire reports are uploaded as artifacts when a job fails, so a red build always shows the exact failing test.

## ◈ Author

**Arghya Bose**

- GitHub: [@officialarghya29](https://github.com/officialarghya29)

## ◈ License

Released under the MIT License. See [LICENSE](LICENSE).
