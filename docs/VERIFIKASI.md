# Verification

## Backend

The latest test run completed successfully on Windows with JDK 21.0.8 and Gradle 8.14.5. Tests and coverage verification were rerun through the Gradle wrapper Java launcher using an existing offline dependency cache.

| Test class | Tests |
|---|---:|
| AuthControllerTest | 7 |
| ProductControllerTest | 13 |
| AuthServiceTest | 6 |
| ProductServiceTest | 9 |
| JwtServiceTest | 6 |
| ApiIntegrationTest | 14 |
| **Total** | **55** |

All 55 tests passed with no failures, errors, or skipped tests. JaCoCo line coverage is **222/226 lines, 98.23%**, with no main-class exclusions. The 60% minimum coverage check passed.

The tests cover controller mappings, input validation, registration and login, BCrypt password storage, JWT verification, authenticated access, CRUD, name and price filters, exact decimal prices, unchanged creation timestamps, JSON errors, CORS, and the active Log4j2 backend.

Integration tests use a random server port and an isolated H2 in-memory database.

Reports:

- `backend/build/reports/tests/test/index.html`
- `backend/build/reports/jacoco/test/html/index.html`

## Executable JAR and persistence

A previous verification run started the executable JAR with an isolated H2 file database and a fixed JWT signing key. Registration, login, create, restart, read, and delete passed. Account data, product values, IDs, and creation timestamps survived the restart.

## Frontend

`npm run build` passed with Node.js 22.19.0, TypeScript 5.8.3, and Vite 7.1.6. Type checking passed and the production build transformed 33 modules.

A previous integration run checked the actual `frontend/src/api.ts` client against the backend through a temporary local static/proxy server. All 20 checks passed, including authentication, CRUD, filters, validation errors, invalid tokens, cancellation, and connection errors.

An offline `npm ci --dry-run --ignore-scripts` check also passed. This checked the install plan and lockfile; it did not perform a clean dependency installation.

## Verification limits

- Initial Gradle distribution download encountered a certificate error. The wrapper was verified with an existing official distribution in a local cache. Certificate validation was kept enabled.
- Network restrictions prevented a clean npm installation from the public registry. Existing public npm packages were used in an ignored local `node_modules` directory for build verification. Application dependency declarations and lockfile URLs use the public npm registry.
- Vite development/preview runtime and browser interaction could not be verified in this environment. Process creation failed with `spawn EPERM`, and Chromium failed to start with an IPC access error. The browser checks are still pending.
- Linux/macOS and cloud deployment have not been tested.

## Manual browser checks

Follow the five local setup steps in the root README, then check:

1. Register, duplicate email rejection, incorrect login, and successful login.
2. Add a product and open its details.
3. Search by name, filter by price, reject an inverted price range, and reset filters.
4. Edit a product and confirm its creation timestamp stays the same.
5. Cancel a delete, then confirm a delete and check that the product disappears.
6. Log out, log in again, and reload the page. Reload should require another login.
