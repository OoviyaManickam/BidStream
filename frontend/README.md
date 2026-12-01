# BidStream Frontend

React + Vite bidding console over the BidStream backend.

## Run

```bash
cd frontend
npm install
npm run dev     # http://localhost:5173
```

The dev server proxies `/api/*` to the API Gateway at `http://localhost:8080`
(start the backend with `docker compose up` from the repo root). When the
gateway is unreachable, the UI automatically falls back to seeded mock data and
shows a **SIMULATED** badge in the sidebar; when live, it shows **LIVE**.

## Scripts
- `npm run dev` — dev server
- `npm run build` — typecheck + production build
- `npm run test` — unit tests (Vitest)

## Notes
- Primary font Poppins; JetBrains Mono for IDs/amounts.
- Theme: dark (default) / light, toggle persisted in localStorage.
- Uses only existing backend endpoints; no service-health or circuit-breaker views.
