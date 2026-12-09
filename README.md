# Auth Service

JWT based user authentication, role based access and product management.

- `/` - REST API built with Spring Boot and PostgreSQL
- `/frontend` - web UI built with Express.js that uses the REST API

Features:

- User sign-up with validation and country restriction (sign-up is blocked from Syria, Afghanistan, Iran, North Korea and Cuba)
- OTP verification of new accounts
- JWT login / logout (logged out tokens cannot be used again)
- Role management - `Standard User` and `Administrator`, only Administrators can open Settings
- Product CRUD with pagination, sorting and filtering, stored in PostgreSQL
- Swagger / OpenAPI documentation and a Postman collection

## Tech stack

- **Backend:** Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, PostgreSQL, JJWT, springdoc-openapi, Lombok, JUnit 5
- **Frontend:** Node.js, Express.js 5, EJS templates

## Setup and running

Repository: https://github.com/manojpatidar1382/auth-service

### 1. Prerequisites

| Tool    | Version     | Needed for | Check with      |
|---------|-------------|------------|-----------------|
| JDK     | 17 or newer | Backend    | `java -version` and `javac -version` |
| Maven   | 3.6.3+      | Backend (optional, the Maven Wrapper is included) | `mvn -v` |
| Node.js | 18 or newer | Frontend   | `node -v`       |
| Git     | any         | Cloning    | `git --version` |

PostgreSQL and Docker are **not** required - an embedded PostgreSQL server is started automatically.
An internet connection is needed on the first run to download dependencies, and for the sign-up country check.

> Make sure a full **JDK** is installed, not only a JRE (`javac -version` must work). If you have several JDKs,
> point `JAVA_HOME` to a JDK 17+ before running Maven, e.g. `export JAVA_HOME=/path/to/jdk-21`.

### 2. Clone the repository

```bash
git clone https://github.com/manojpatidar1382/auth-service.git
cd auth-service
```

### 3. Start the backend (Spring Boot API)

```bash
mvn spring-boot:run
```

Without Maven installed, use the wrapper instead:

```bash
./mvnw spring-boot:run        # Linux / Mac
mvnw.cmd spring-boot:run      # Windows
```

The first start takes a minute or two while Maven downloads the dependencies (including the PostgreSQL binaries).
The backend is ready when the log shows:

```
DB_URL not set - started embedded PostgreSQL on port 5xxxx
Started AuthServiceApplication in 3.1 seconds
```

The API now runs on **http://localhost:8080**. Opening it in the browser redirects to **Swagger UI**
(http://localhost:8080/swagger-ui.html), where every endpoint can be tried out.

The database tables are created automatically. Data is kept only while the application is running and is reset on restart.

### 4. Start the frontend (Express.js)

Keep the backend running and open a **second terminal** in the project folder:

```bash
cd frontend
npm install       # first time only
npm start
```

The frontend is ready when it prints `Frontend running on http://localhost:3000 (API: http://localhost:8080)`.
Open **http://localhost:3000** in the browser.

### 5. Try it out

1. **Sign up** at http://localhost:3000/signup, e.g. username `john_smith01`, email `john_smith@example.com`,
   password `Secret@123`, user type `Standard User`.
2. You are taken to **Verify OTP** - the OTP is shown at the top of the page (it is also printed in the backend log).
3. **Login** - you land on the **Dashboard** showing `Welcome john_smith01`.
4. A wrong password redirects to the **Error** page showing `Login Failed`.
5. **Products** - add, edit, delete, search, filter, sort and page through products.
6. **Settings** - shows "Access denied" for a Standard User. Sign up a second user with user type `Administrator` to open it.
7. **Logout** - shows `john_smith01 Logged Out`; the dashboard is no longer accessible with the old session.

The same flow can be run against the API directly with Swagger UI or the Postman collection (see [API documentation](#api-documentation)).

### 6. Run the tests (optional)

```bash
mvn test
```

The tests use the embedded PostgreSQL as well and do not need any setup.

### 7. Stop the applications

Press `Ctrl + C` in each terminal.

### Using your own PostgreSQL (optional)

Create a database and pass the connection details as environment variables when starting the backend:

```bash
createdb auth_db
DB_URL=jdbc:postgresql://localhost:5432/auth_db DB_USERNAME=postgres DB_PASSWORD=yourpassword mvn spring-boot:run
```

On Windows (PowerShell):

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/auth_db"; $env:DB_USERNAME="postgres"; $env:DB_PASSWORD="yourpassword"
mvn spring-boot:run
```

With an external database the data is kept between restarts.

### Troubleshooting

| Problem | Solution |
|---------|----------|
| `release version 17 not supported` or `No compiler is provided` | Maven is running on an old JDK or a JRE. Set `JAVA_HOME` to a JDK 17+ |
| `No plugin found for prefix 'spring-boot'` | The command was run outside the project folder. `cd auth-service` first |
| `Port 8080 was already in use` | Stop the other application, or start with another port: `PORT=8081 mvn spring-boot:run` and run the frontend with `API_URL=http://localhost:8081 npm start` |
| Frontend shows "backend API is not reachable" | Start the backend first and check that `API_URL` points to it |
| Embedded PostgreSQL fails to start when running as `root` | PostgreSQL refuses to run as root - run as a normal user, or use your own PostgreSQL via `DB_URL` |
| Sign-up shows country "Unknown" | The location service (ip-api.com) could not be reached; the sign-up is allowed by default (see Design notes) |

### Frontend configuration

| Variable        | Default                 | Description                            |
|-----------------|-------------------------|----------------------------------------|
| `API_URL`       | `http://localhost:8080` | URL of the Spring Boot API             |
| `PORT`          | `3000`                  | Frontend port                          |
| `COOKIE_SECRET` | random on each start    | Secret used to sign the session cookie |

### Backend configuration

All settings are in `src/main/resources/application.properties`. The ones you may want to change:

| Variable / property                  | Default            | Description                                                         |
|--------------------------------------|--------------------|---------------------------------------------------------------------|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | empty            | External PostgreSQL. Embedded PostgreSQL is used when `DB_URL` is empty |
| `JWT_SECRET`                         | development key    | Base64 HMAC key used to sign tokens, always override in production  |
| `JWT_EXPIRATION_MS`                  | `3600000` (1 hour) | Token validity                                                      |
| `PORT`                               | `8080`             | Server port                                                         |
| `app.signup.blocked-countries`       | `SY,AF,IR,KP,CU`   | ISO country codes not allowed to sign up                            |
| `app.otp.include-in-response`        | `true`             | Return the OTP in the API response (no email/SMS provider is set up) |


## API documentation

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

To call secured endpoints from Swagger, login first, click **Authorize** and paste the token.

The Postman collection is in [`postman/auth-service.postman_collection.json`](postman/auth-service.postman_collection.json).
Import it and run the requests from top to bottom; OTPs and tokens are stored in collection variables automatically.

## Endpoints

| Method | URL                       | Access        | Description                                             |
|--------|---------------------------|---------------|---------------------------------------------------------|
| POST   | `/api/auth/signup`        | Public        | Register a user, returns an OTP                          |
| POST   | `/api/auth/verify-otp`    | Public        | Verify the account with the OTP                          |
| POST   | `/api/auth/resend-otp`    | Public        | Generate a new OTP                                       |
| POST   | `/api/auth/login`         | Public        | Login, returns a JWT                                     |
| POST   | `/api/auth/logout`        | Authenticated | Logout, the token is invalidated                         |
| GET    | `/api/dashboard`          | Authenticated | Returns `Welcome <Username>`                             |
| GET    | `/api/settings`           | Administrator | Settings, other users get 403                            |
| GET    | `/api/products`           | Authenticated | List products with paging, sorting and filters          |
| GET    | `/api/products/{id}`      | Authenticated | Get a product                                            |
| POST   | `/api/products`           | Authenticated | Create a product                                         |
| PUT    | `/api/products/{id}`      | Authenticated | Update a product                                         |
| DELETE | `/api/products/{id}`      | Authenticated | Delete a product                                         |

Secured endpoints expect the header `Authorization: Bearer <token>`.

### Example flow

```bash
# 1. Sign up (the response contains the OTP)
curl -X POST http://localhost:8080/api/auth/signup -H "Content-Type: application/json" \
  -d '{"username":"john_smith01","email":"john_smith@example.com","password":"Secret@123","userType":"Standard User"}'

# 2. Verify the OTP
curl -X POST http://localhost:8080/api/auth/verify-otp -H "Content-Type: application/json" \
  -d '{"username":"john_smith01","otp":"<otp>"}'

# 3. Login
curl -X POST http://localhost:8080/api/auth/login -H "Content-Type: application/json" \
  -d '{"username":"john_smith01","password":"Secret@123"}'

# 4. Dashboard -> {"message":"Welcome john_smith01"}
curl http://localhost:8080/api/dashboard -H "Authorization: Bearer <token>"

# 5. Logout -> {"message":"john_smith01 Logged Out"}
curl -X POST http://localhost:8080/api/auth/logout -H "Authorization: Bearer <token>"
```

### Product list parameters

`GET /api/products?page=0&size=10&sort=price,desc&name=mouse&category=Electronics&minPrice=100&maxPrice=5000`

- `page`, `size` - page number (from 0) and page size (max 100)
- `sort` - `field,asc|desc`, allowed fields: `id`, `name`, `category`, `price`, `quantity`, `createdAt`, `updatedAt`
- `name` - part of the product name (case insensitive)
- `category` - exact category (case insensitive)
- `minPrice`, `maxPrice` - price range

## Validation rules

| Field     | Rule                                                                                            |
|-----------|-------------------------------------------------------------------------------------------------|
| Username  | 8 to 50 characters (letters, digits, `.`, `_`, `-`)                                            |
| Email     | Valid email that contains `@` and `_`                                                            |
| Password  | 8 to 12 characters with at least 1 uppercase, 1 lowercase, 1 number and 1 special character     |
| User Type | `Standard User` or `Administrator`                                                              |

## Error responses

All errors use the same format:

```json
{
  "timestamp": "2026-01-01T10:00:00Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Login Failed",
  "path": "/api/auth/login"
}
```

| Status | When                                                                        |
|--------|-----------------------------------------------------------------------------|
| 400    | Validation errors (with `fieldErrors`), invalid OTP, malformed JSON          |
| 401    | `Login Failed`, missing / invalid / expired / logged out token               |
| 403    | Sign-up from a restricted country, account not verified, non admin on Settings |
| 404    | Product not found                                                           |
| 409    | Username or email already registered                                         |

## Frontend

The Express.js app renders the pages on the server (EJS) and calls the Spring Boot API from the server side.

| Page             | URL                    | Notes                                                        |
|------------------|------------------------|--------------------------------------------------------------|
| Sign up          | `/signup`              | Shows the API validation messages next to each field         |
| Verify OTP       | `/verify-otp`          | The OTP is shown after sign-up (no email/SMS provider)       |
| Login            | `/login`               | On success redirects to the dashboard                        |
| Error            | `/error`               | Invalid login redirects here and shows `Login Failed`        |
| Dashboard        | `/dashboard`           | Shows `Welcome <Username>`                                   |
| Settings         | `/settings`            | Administrators only, other users see an access denied page   |
| Products         | `/products`            | Search, filter by category and price, sort and paging       |
| Add / edit       | `/products/new`, `/products/{id}/edit` |                                              |
| Logout           | button in the top bar  | Shows `<Username> Logged Out` on the login page              |

The JWT is stored in a signed, `httpOnly`, `SameSite=Strict` cookie so it is not accessible from JavaScript in the browser.
When the API rejects the token (expired or logged out) the user is sent back to the login page.

## Design notes

- **Passwords** are hashed with BCrypt (strength 12), never stored in plain text.
- **JWT** tokens are signed with HMAC-SHA and contain the username (`sub`), role, issuer, issued-at, expiration
  and a unique id (`jti`). Sessions are stateless.
- **Logout** adds the token id to an in-memory blacklist until the token expires, so the token is rejected
  by every endpoint afterwards. In a multi-instance setup this would move to Redis or the database.
- **Country check** - the client IP is resolved to a country with [ip-api.com](https://ip-api.com).
  When the app is called from localhost the public IP of the machine is used, which is the user's current location.
  The `X-Forwarded-For` header is honoured (for proxies), which also allows testing the restriction from Postman,
  e.g. `X-Forwarded-For: 5.160.0.1` (Iran). If the lookup service is unreachable the sign-up is allowed by default;
  set `app.geo.allow-on-lookup-failure=false` to reject instead. In production the header should only be trusted
  from a known proxy (`app.geo.trust-forwarded-header`).
- **OTP** - 6 digits, valid for 5 minutes, max 5 attempts, kept in memory. Since there is no mail/SMS provider
  it is written to the log and returned in the sign-up response (`app.otp.include-in-response`).
- **Injection** - all queries go through JPA with bound parameters, sort fields are whitelisted and
  `LIKE` wildcards in filters are escaped. All input is validated with Bean Validation.
