# Transaction Repair System (TRS)

Backend proof of concept for the BNP Paribas transaction-repair use case.

## Stack
- Java 25, Spring Boot 4.1.3
- PostgreSQL, Spring Data JPA, Liquibase
- Spring Scheduler + PostgreSQL `FOR UPDATE SKIP LOCKED`
- Transactional Outbox; at-least-once delivery with downstream idempotency key
- WireMock standalone for local external API simulation

## Architecture
1. `POST /api/v1/transactions` durably stores a transaction as `RECEIVED` and returns 202.
2. `TransactionProcessingWorker` claims rows in a short DB transaction, then calls getCode outside that transaction.
3. Missing customer code creates a `REPAIR_REQUIRED` transaction and an OPEN repair record. Technical failures are retried with database-backed backoff; after five retries they are parked for support.
4. Successful enrichment updates the transaction and inserts an outbox event in the same DB transaction.
5. `OutboxPublisher` claims outbox rows in a short DB transaction, calls downstream outside a DB transaction, then acknowledges delivery in a new transaction.
6. Manual release updates the transaction to `RETRY_PENDING`; the processing worker picks it up again.

## Prerequisites
- JDK 25 (`java -version`)
- Maven 3.9+
- PostgreSQL 16+
- WireMock standalone 3.x JAR (download from https://wiremock.org/)

Create database:
```sql
CREATE DATABASE transaction_repair;
```

Set environment variables if your local credentials differ:
```bash
export DB_URL=jdbc:postgresql://localhost:5432/transaction_repair
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
```

## Start mock external systems
Open two terminal windows from the project root. Use the WireMock standalone JAR you downloaded:
```bash
java -jar wiremock-standalone.jar --port 9091 --root-dir wiremock/getcode
java -jar wiremock-standalone.jar --port 9092 --root-dir wiremock/downstream
```

Mappings included:
- `CUST1001`: getCode 200
- `CUST1002`: code missing (404 with `CODE_NOT_FOUND`)
- `CUST1003`: technical failure (503)
- `CUST1004`: delayed response (10 seconds; client timeout is 5 seconds)
- downstream: HTTP 200 by default; a payload containing `TXN-DOWNSTREAM-FAIL` receives HTTP 503

To simulate timeout, add a WireMock mapping with `fixedDelayMilliseconds` greater than the application's HTTP timeout (configure the client timeout before using this scenario).

## Run application
```bash
mvn clean spring-boot:run
```
Liquibase creates the schema automatically. Swagger UI: http://localhost:8080/swagger-ui/index.html
Health: http://localhost:8080/actuator/health

## Demonstration
### 1. Successful transaction
```bash
curl -i -X POST http://localhost:8080/api/v1/transactions \
 -H 'Content-Type: application/json' \
 -d '{"transactionRef":"TXN-1001","customerId":"CUST1001","amount":1250.00,"currency":"INR"}'
```
The transaction should move RECEIVED -> PROCESSING -> READY_FOR_DELIVERY -> COMPLETED.

### 2. Missing code / repair
Submit with `customerId":"CUST1002"`. Find it using:
```bash
curl 'http://localhost:8080/api/v1/repairs?page=0&size=20'
```
Create a successful WireMock mapping for that customer (or use WireMock Admin API), then release using the transaction ID:
```bash
curl -X POST http://localhost:8080/api/v1/repairs/{transactionId}/release \
 -H 'Content-Type: application/json' -H 'X-Operator-Id: support.user' \
 -d '{"remarks":"Customer code created in source application"}'
```
The release endpoint returns `202 Accepted` when the repair is queued for asynchronous reprocessing. The getCode mapping must return a customer code first; otherwise, the worker will mark the transaction as requiring repair again. Once enrichment succeeds, the outbox publisher delivers it.

### 3. Bulk release
```bash
curl -X POST http://localhost:8080/api/v1/repairs/bulk-release \
 -H 'Content-Type: application/json' -H 'X-Operator-Id: support.user' \
 -d '{"transactionIds":["<transaction-uuid-1>","<transaction-uuid-2>"],"remarks":"Codes created"}'
```

## APIs
- `POST /api/v1/transactions`
- `GET /api/v1/transactions/{id}`
- `GET /api/v1/repairs?page=0&size=20`
- `GET /api/v1/repairs/{transactionId}`
- `POST /api/v1/repairs/{transactionId}/release` (returns a 202 JSON confirmation)
- `POST /api/v1/repairs/bulk-release`
- `GET /api/v1/repairs/{transactionId}/history`
- Actuator health/info/metrics

## Important limitations to discuss
This is an interview proof of concept, not a production deployment. The operator header is a local demonstration identity, not authentication; production must use SSO/OIDC and role-based authorization. The mock downstream does not persist idempotency keys; a real downstream must deduplicate by the supplied `Idempotency-Key`. Worker leases should be renewed for long calls and stale PROCESSING rows should be recovered by a lease-reaper. Add explicit HTTP connect/read timeouts, structured logging, metrics, and integration tests before production. Batch release is synchronous only for validation/status changes; actual transaction work remains asynchronous.

## Tests
Run the unit tests with:
```bash
mvn test
```
The included unit test verifies that business and technical exceptions route to the intended failure strategies. Testcontainers dependencies are included for adding database-backed integration tests; the proof-of-concept package does not yet include a full Testcontainers end-to-end suite.
