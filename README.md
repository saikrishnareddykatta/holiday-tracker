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

To point the dev proxy at a backend on another port: `API_PROXY_TARGET=http://localhost:8081 npm run dev`.

`npm run build` typechecks and writes a static bundle to `frontend/dist`. For a deployed build where the API lives on another origin, set `VITE_API_URL` (e.g. `https://api.example.com`) at build time and add that frontend origin to the backend's `CORS_ORIGINS`.

## Tests

Backend tests (need Docker running, they start a throwaway Postgres via Testcontainers):

```bash
cd backend && mvn verify
```

CI (`.github/workflows/ci.yml`) runs on every push to `main` and every pull request: `mvn verify` for the backend (including the Testcontainers integration tests) and a typecheck + production build for the frontend.

## How items work

You add an item by **searching for it by name**. The backend searches every connected product source at once and you pick the right result. From then on the item is *linked* to that store product, and its price and stock are refreshed automatically:

- a scheduled job (`PriceCheckJob`) re-checks every linked item (default every 30 minutes);
- **Check now** on a card re-checks one item immediately;
- a watched item that goes from out of stock to in stock triggers the restock alert (currently a log line; email comes later).

If nothing matches you can still add the name on its own. Such items aren't linked: you set their stock by hand.

### Product sources

Sources implement `ProductSource` (`backend/src/main/java/com/holidaytracker/catalog`). Every source bean is searched in parallel; a source that errors or is slower than `app.catalog.search-timeout` is skipped, so one bad store never breaks search. Today there are two **demo stores** with made-up products and prices (they nudge prices and stock on each check so the checker has something to react to). Real sources (retailer or shopping-search APIs) are added as new `ProductSource` beans, each enabled only when its API key is configured.

| Setting | Env var | Default |
|---|---|---|
| `app.catalog.demo.enabled` | `CATALOG_DEMO_ENABLED` | `true` |
| `app.catalog.search-timeout` | | `PT5S` |
| `app.price-check.enabled` | `PRICE_CHECK_ENABLED` | `true` |
| `app.price-check.interval` | `PRICE_CHECK_INTERVAL` | `PT30M` |

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/products/search?q=headphones` | Search all product sources |
| GET | `/api/items?stock=OUT_OF_STOCK&watch=true` | List, with optional filters |
| POST | `/api/items` | Create an item (linked or name-only) |
| GET | `/api/items/{id}` | Get one item |
| PUT | `/api/items/{id}` | Update name, price range, restock watch |
| POST | `/api/items/{id}/refresh` | Re-check a linked item's price and stock now |
| PATCH | `/api/items/{id}/stock` | Set stock by hand (name-only items) |
| DELETE | `/api/items/{id}` | Delete an item |

Track a product picked from search (price, stock and link come from the store):

```json
{ "name": "Noise-Cancelling Wireless Headphones", "source": "demo-b", "productId": "headphones-nc",
  "minPrice": 100, "maxPrice": 250, "restockWatch": true }
```

Name-only item:

```json
{ "name": "Hand-knitted scarf", "maxPrice": 40 }
```

## Roadmap

- [x] REST API, validation, Flyway migration, integration tests
- [x] React + TypeScript UI (list, filters, add/edit, stock + restock-watch toggles)
- [ ] Auth (Cognito or JWT)
- [x] Product search across multiple sources (demo stores for now), scheduled price/stock checks
- [ ] Real product sources (several, not just one)
- [ ] Price history
- [ ] Email notifications (Amazon SES)
- [x] Git + GitHub Actions CI (tests + frontend build)
- [ ] Deploy to AWS (S3 + CloudFront, ECS Fargate or App Runner, RDS) (CD via GitHub Actions)
