# Loan Approval Workflow System

Advanced Spring Boot assignment implementing a multi-stage, auditable loan approval backend.

## Features

- Submit loan applications with Bean Validation.
- Idempotent application submission using `Idempotency-Key`.
- Workflow stages: `SUBMITTED -> VERIFIED -> RISK_ASSESSMENT -> APPROVED/REJECTED/MANUAL_REVIEW`.
- Explicit state machine validation for every status transition.
- Threshold and risk-based auto approval, rejection, and manual review.
- JPA relationships for `LoanApplication`, `Verification`, and `Approval`.
- Audit logging for submission and every workflow transition.
- Transactional service layer with pessimistic row locking and optimistic `@Version` control.
- Efficient fetch plans for application detail/list responses.

## Run

```bash
mvn spring-boot:run
```

The app uses MySQL by default:

```bash
export DB_HOST='localhost'
export DB_PORT='3306'
export DB_NAME='loan_approval'
export DB_USERNAME='root'
export DB_PASSWORD='12345678'
mvn spring-boot:run
```

To use an external MySQL server, replace `DB_HOST` with the remote server IP/hostname:

```bash
export DB_HOST='your-mysql-server-ip'
export DB_PORT='3306'
export DB_NAME='loan_approval'
export DB_USERNAME='root'
export DB_PASSWORD='your_mysql_password'
mvn spring-boot:run
```

You can also provide the full JDBC string with `DB_URL`. If these environment variables are not set, the local defaults above are used.

## API

Submit:

```bash
curl -X POST http://localhost:8080/api/loan-applications \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: demo-001' \
  -d '{
    "applicantName": "Asha Rao",
    "applicantEmail": "asha@example.com",
    "requestedAmount": 30000,
    "annualIncome": 120000,
    "creditScore": 780,
    "existingDebt": 10000
  }'
```

Verify:

```bash
curl -X POST http://localhost:8080/api/loan-applications/1/verify \
  -H 'Content-Type: application/json' \
  -d '{"identityVerified": true, "incomeVerified": true, "notes": "Documents matched"}'
```

Move to risk assessment:

```bash
curl -X POST http://localhost:8080/api/loan-applications/1/risk-assessment
```

Run risk decision:

```bash
curl -X POST http://localhost:8080/api/loan-applications/1/risk-assessment/decision
```

Manual decision:

```bash
curl -X POST http://localhost:8080/api/loan-applications/1/manual-decision \
  -H 'Content-Type: application/json' \
  -d '{"outcome": "APPROVED", "reason": "Reviewed and approved by loan officer"}'
```

Audit trail:

```bash
curl http://localhost:8080/api/loan-applications/1/audit-logs
```

## Tests

```bash
mvn test
```
