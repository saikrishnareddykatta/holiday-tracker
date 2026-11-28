# Holiday Shopping Tracker

Track the items you want to buy, set price ranges, see stock status, and flag items to be alerted about when they're back in stock.

**Stack:** React + TypeScript (Vite) · Java 21 + Spring Boot 3 · PostgreSQL + Flyway · AWS (planned)

## Run the backend locally

Requirements: JDK 21, Maven (or the IntelliJ Maven tool window), Docker.

```bash
docker compose up -d db          # PostgreSQL on :5432
cd backend
mvn spring-boot:run              # or run HolidayTrackerApplication from IntelliJ
```

- API: http://localhost:8080/api/items
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

## Run the frontend locally

Requirements: Node 18+.

```bash
cd frontend
npm install
npm run dev                      # http://localhost:5173, proxies /api to :8080
```

`npm run build` typechecks and writes a static bundle to `frontend/dist`. For a deployed build where the API lives on another origin, set `VITE_API_URL` (e.g. `https://api.example.com`) at build time and add that frontend origin to the backend's `CORS_ORIGINS`.

## Tests

Backend tests (need Docker running, they start a throwaway Postgres via Testcontainers):

```bash
cd backend && mvn verify
```

CI (`.github/workflows/ci.yml`) runs on every push to `main` and every pull request: `mvn verify` for the backend (including the Testcontainers integration tests) and a typecheck + production build for the frontend.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/items?stock=OUT_OF_STOCK&watch=true` | List, with optional filters |
| POST | `/api/items` | Create an item |
| GET | `/api/items/{id}` | Get one item |
| PUT | `/api/items/{id}` | Update an item |
| PATCH | `/api/items/{id}/stock` | Change stock status |
| DELETE | `/api/items/{id}` | Delete an item |

Example body:

```json
{ "name": "LEGO Icons set", "url": "https://example.com/p/1", "minPrice": 50, "maxPrice": 120,
  "currentPrice": 99.99, "stockStatus": "OUT_OF_STOCK", "restockWatch": true }
```

## Roadmap

- [x] REST API, validation, Flyway migration, integration tests
- [x] React + TypeScript UI (list, filters, add/edit, stock + restock-watch toggles)
- [ ] Auth (Cognito or JWT)
- [ ] `PriceProvider` interface (mock + real provider), scheduled checks, price history
- [ ] Email notifications (Amazon SES)
- [x] Git + GitHub Actions CI (tests + frontend build)
- [ ] Deploy to AWS (S3 + CloudFront, ECS Fargate or App Runner, RDS) (CD via GitHub Actions)
