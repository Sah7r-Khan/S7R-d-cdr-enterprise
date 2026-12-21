# S7R-d cdr-enterprise

[![CI](https://github.com/Sah7r-Khan/S7R-d-cdr-enterprise/actions/workflows/ci.yml/badge.svg)](https://github.com/Sah7r-Khan/S7R-d-cdr-enterprise/actions/workflows/ci.yml)

A small, dependency-free microservice version of S7R-d's call-record analytics: ingest call detail records (CDRs), score caller risk, and see activity by cell tower in a React dashboard. By **S7R-d [Built Different]**.

For the full Postgres + Neo4j call-graph pipeline see [S7R-d-cdr-intel](https://github.com/Sah7r-Khan/S7R-d-cdr-intel). This repo is the lightweight multi-service layout.

## Screenshots

![CDR dashboard](dashboard.png)

_Screenshot uses synthetic sample data._

## Services

| Service | Port | Endpoints |
| --- | --- | --- |
| ingestion | 8081 | `POST /ingest`, `GET /count`, `GET /health` |
| analytics | 8082 | `GET /analytics/summary`, `GET /analytics/risk`, `GET /health` |
| geo | 8083 | `GET /geo/cell/{id}`, `GET /geo/activity`, `GET /health` |

All three share an append-only JSON-lines file (`CDR_STORE`, default `data/cdr.jsonl`). Java 17+ and the JDK are the only requirements: no Maven or Spring needed.

## Run

```bash
bash scripts/test.sh      # build, Java smoke tests, Python tests
bash scripts/run-all.sh   # start all three services

curl -X POST localhost:8081/ingest -d '{"caller":"923001111111","receiver":"923002222222","imei":"123456789012345","cellId":"CELL-001","network":"X","callTime":"2026-01-05T14:30:00","duration":120}'
curl localhost:8082/analytics/risk
```

Dashboard: `cd frontend/dashboard && npm install && npm run dev`.

## Security

Set `CDR_API_KEY` to require an `X-API-Key` header on every endpoint except `/health`. With no key set the services are open, which is only suitable for local development. Do not expose them to the internet without a key and TLS in front.

## Risk rules

Scores are transparent rules, not a trained model: mostly very short calls, calling 10+ different numbers, mostly night calls, and one number used with 3+ devices. See `services/analytics/.../Risk.java` and `ai-engine/anomaly.py`.

## Cell data

`data/cells.csv` holds two sample rows. Replace it with real tower data (`cellId,lat,lon,label`) to get locations.

## Status

- Tested: Java smoke test (ingest, validation, analytics, geo), Python tests, dashboard production build. All of these run on every push in GitHub Actions.
- Not yet tested: `infra/docker-compose.yml` under Docker.
- Not included yet: Postgres/Neo4j/Kafka/Redis storage and streaming (the original scaffold listed them but nothing used them), user accounts.
