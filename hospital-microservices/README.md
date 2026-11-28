# Virtual Hospital Management System - Microservices Backend

Spring Boot 3.2.5 · Spring Cloud 2023.0.3 · Java 21 · MySQL · JWT

## Architecture

```
React (5173) ──► API Gateway (8080) ──┬─► auth-service     (8081)  hospital_auth_db
                  JWT check + roles   ├─► patient-service  (8082)  hospital_patient_db ──Feign──┐
                                      ├─► doctor-service   (8083)  hospital_doctor_db   ◄───────┘
                                      └─► pharmacy-service (8084)  hospital_pharmacy_db

Discovery Server / Eureka (8761)  ◄── every service registers here
Config Server (8888)              ──► every service reads its config from here
```

| Rubric | Where |
|---|---|
| 1. Microservices, Service Discovery & Configuration | 4 business services, `discovery-server` (Eureka), `config-server` (+ `config-server/src/main/resources/config-repo/*.yml`) |
| 3. JWT Authentication & Security | `auth-service` issues JWT, BCrypt passwords; `hospital-common` (`JwtUtil`, `JwtAuthFilter`, `CommonSecurityConfig`); roles `ADMIN / DOCTOR / PATIENT / PHARMACIST` via `@PreAuthorize`; uniform 401/403 JSON errors |
| 4. API Gateway & Service Integration | `api-gateway` (routes `lb://service-name`, global JWT filter, CORS); `patient-service → doctor-service` via OpenFeign + Eureka, JWT forwarded, errors translated (404/503) |
| 5. Testing, Validation & Demonstration | Unit + integration tests in every module (`mvn test`), Bean Validation on all request DTOs, `VHMS.postman_collection.json` for the end-to-end demo |

## Run

Prerequisites: JDK 21, Maven 3.9+ (or STS/Eclipse), MySQL 8 running on `localhost:3306` (user `root` / password `root`; change with env vars `DB_USER`, `DB_PASSWORD`).
Databases are created automatically (`createDatabaseIfNotExist=true`).

```
mvn clean install -DskipTests       # once, in this folder
start-all.bat                       # Windows   (or ./start-all.sh)
```

Manual order (e.g. in STS, right-click → Run As → Spring Boot App):
1. `DiscoveryServerApplication`  (wait until http://localhost:8761 opens)
2. `ConfigServerApplication`
3. `AuthServiceApplication`, `DoctorServiceApplication`, `PatientServiceApplication`, `PharmacyServiceApplication`
4. `ApiGatewayApplication`

Run all tests: `mvn test`

## Seeded demo accounts (auth-service)

| Role | Email | Password |
|---|---|---|
| ADMIN | admin@vhms.com | Admin@123 |
| DOCTOR | doctor@vhms.com | Doctor@123 |
| PATIENT | patient@vhms.com | Patient@123 |
| PHARMACIST | pharmacist@vhms.com | Pharma@123 |

(turn off with `app.seed-demo-users: false` in `config-repo/auth-service.yml`)

## API (all through http://localhost:8080)

| Method & path | Who |
|---|---|
| POST `/api/auth/signup`, `/api/auth/login` | public |
| GET `/api/auth/me` | any logged-in user |
| GET `/api/admin/users`, DELETE `/api/admin/users/{id}` | ADMIN |
| GET `/api/doctors`, `/api/doctors/{id}` | any logged-in user |
| POST/PUT/DELETE `/api/doctors` | ADMIN |
| POST `/api/patients` (book) | PATIENT, ADMIN |
| GET `/api/patients` | ADMIN, DOCTOR |
| GET `/api/patients/my` | PATIENT |
| PATCH `/api/patients/{id}/status` | DOCTOR, ADMIN |
| DELETE `/api/patients/{id}` | ADMIN |
| GET `/api/medicines` | ADMIN, DOCTOR, PHARMACIST |
| POST/PUT `/api/medicines`, `/{id}/restock` | ADMIN, PHARMACIST |
| POST `/api/medicines/{id}/dispense` | PHARMACIST |
| DELETE `/api/medicines/{id}` | ADMIN |

Errors always look like:
`{ "timestamp": "...", "status": 400, "error": "Bad Request", "message": "Validation failed", "path": "/api/patients", "errors": { "phone": "Phone number is invalid" } }`
