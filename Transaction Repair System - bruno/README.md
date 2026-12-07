# Transaction Repair System - Bruno collection

## Open in Bruno

1. Extract this ZIP.
2. Open Bruno.
3. Choose **Open Collection**.
4. Select the `Transaction Repair System` folder (the folder containing `bruno.json`).
5. Ensure the Spring Boot application is running at `http://localhost:8080`.
6. Run the requests in sequence as needed.

## Requests

1. Submit transaction - success (`CUST1001`)
2. Submit transaction - missing code (`CUST1002`)
3. List repairs
4. Submit transaction - downstream technical retry (`CUST1001`, transaction reference contains `TXN-DOWNSTREAM-FAIL`)

The downstream technical retry request succeeds at getCode, then receives the configured downstream `503` and schedules an outbox retry. Use a unique transaction reference if you run it more than once.
