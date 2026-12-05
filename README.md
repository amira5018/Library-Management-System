# Library Management System

Spring Boot 4.1.3 · Spring Cloud 2025.1.4 · Java 21 · MongoDB 8. See `PLAN.md` for the full design.

## Current status

| Module | Port | Status |
|---|---|---|
| `shared` | — | Done: ApiResponse, PageResponse, exceptions, SecurityConfig, logging, AOP, OpenAPI |
| `members-service` | 8081 | Done |
| `discovery-server` | 8761 | Not started |
| `api-gateway` | 8080 | Not started |
| `books-service` | 8082 | Not started |
| `loans-service` | 8083 | Not started |
| `fines-service` | 8084 | Not started |

## Run members-service

### Option A: MongoDB in Docker, service in IntelliJ (best for development)

1. `cp .env.example .env` and change the values.
2. `docker compose up -d mongo`
3. In IntelliJ, open the root `pom.xml` as a project.
4. Run `MembersApplication` with these environment variables:
   ```
   JWT_SECRET=change-this-secret-to-32-or-more-characters
   ADMIN_EMAIL=admin@library.local
   ADMIN_PASSWORD=Admin12345
   EUREKA_ENABLED=false
   DB_URL=mongodb://library:changeme@localhost:27017/members_db?authSource=admin
   ```

### Option B: everything in Docker

```
cp .env.example .env
docker compose up --build
```

### Tests

```
mvn clean verify
```

## Try it (port 8081 until the gateway exists)

```bash
# Register
curl -X POST localhost:8081/api/auth/register -H "Content-Type: application/json" \
  -d '{"fullName":"Sara Ali","email":"sara@mail.com","password":"password123","phone":"+201001234567"}'

# Log in as admin, copy data.accessToken
curl -X POST localhost:8081/api/auth/login -H "Content-Type: application/json" \
  -d '{"email":"admin@library.local","password":"Admin12345"}'

# List members (staff only)
curl localhost:8081/api/members -H "Authorization: Bearer <token>"
```

OpenAPI JSON: `http://localhost:8081/api-docs/members`. The Swagger UI will live on the gateway.
