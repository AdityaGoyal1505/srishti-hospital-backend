#!/usr/bin/env bash
# Creates the Google Play / App Store demo patient (+919876543210) and sample bookings.
# Uses your Hospital/.env / env vars for the database. Does not start the HTTP server.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

if [[ -f .env ]]; then
  set -a
  # shellcheck disable=SC1091
  source .env
  set +a
fi

echo "Seeding store review account (hospital.store-review.run-seed=true)…"
mvn -q -DskipTests spring-boot:run \
  -Dspring-boot.run.arguments="--hospital.store-review.run-seed=true,--spring.main.web-application-type=none"