# Product Management

A standalone product management application with a Java REST API and a simple React frontend.

## Features

- User registration and login with BCrypt password hashing and JWT authentication.
- Product create, list, detail, update, and delete.
- Search by name and filter by an inclusive price range.
- Input validation, JSON error responses, and Log4j2 logging.
- Simple product table, add/edit forms, and delete confirmation.
- Backend controller, service, and integration tests with a 60% minimum line coverage check.

## Stack

Java 21, Spring Boot 4.2.0, Gradle 8.14.5, Spring Security, Spring Data JPA, H2, Log4j2, React 19.1.1, TypeScript 5.8.3, and Vite 7.1.6.

## Run locally in five steps

Requirements: JDK 21 with `JAVA_HOME` configured, Node.js 22.12 or later in the 22.x series, npm, and internet access for the first dependency download. Check the versions with `java -version` and `node --version`.

1. Clone or download this repository and open the project folder.
2. Open a terminal in `backend`. Run `gradlew.bat build` on Windows or `sh ./gradlew build` on Linux/macOS, then run `java -jar build/libs/product-management.jar`. Keep this terminal open. The API runs at `http://127.0.0.1:18080`.
3. Open another terminal in `frontend`. Run `npm ci`, then `npm run dev`. Keep this terminal open.
4. Open `http://127.0.0.1:5173`. Select **Create account**, register, log in, and manage products. The public health endpoint is `http://127.0.0.1:18080/api/health`.
5. Press Ctrl+C in both terminals when finished. Product and account data remain in `backend/data/products.mv.db` for the next run.

Always start the backend from its own folder so the database location stays the same. No separate database server is required.

## Build and test

From `backend`, run `gradlew.bat build` on Windows or `sh ./gradlew build` on Linux/macOS. This runs the tests, verifies the coverage minimum, and builds the executable JAR.

- Test report: `backend/build/reports/tests/test/index.html`.
- Coverage report: `backend/build/reports/jacoco/test/html/index.html`.

From `frontend`, run `npm run build` to check TypeScript and produce `frontend/dist`. Run `npm run preview` to try that build locally while the backend is running. Both Vite development and preview proxy `/api` to the backend.

See [verification results](docs/VERIFIKASI.md) for the checks that were run and their limits.

## Assumptions

- Login uses email and password. Emails are case-insensitive; passwords are not trimmed.
- All authenticated users can manage all products. There are no admin roles or product ownership rules.
- The backend creates product IDs and creation timestamps. Updating a product preserves its creation time.
- Product names are required. Descriptions are optional. Prices are positive decimal values with at most two decimal places. No currency is assumed.
- Name search is case-insensitive. Combined filters use AND. Product lists are ordered by newest ID first and do not use pagination.
- JWTs expire after 30 minutes. The frontend keeps the token in memory, so reloading the page requires another login. Logout removes the frontend token; already issued tokens remain valid until expiry.
- H2 file storage is used for a simple local setup. Tests use an isolated in-memory database.

## Configuration and documentation

The backend uses a temporary JWT signing key by default. Set `JWT_SECRET` to a stable secret of at least 32 UTF-8 bytes when tokens must survive a backend restart. Production hosting requires HTTPS, persistent storage, and suitable database credentials.

- [Backend setup and configuration](backend/README.md)
- [Frontend setup and behavior](frontend/README.md)
- [API endpoints and examples](docs/API.md)
- [Verification results](docs/VERIFIKASI.md)

The backend and frontend have their own builds and configuration. Cloud deployment is not included.
