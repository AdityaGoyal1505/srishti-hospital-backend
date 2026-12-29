#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [[ ! -f .env ]]; then
  echo "Missing .env — copy .env.example or use the project .env template." >&2
  exit 1
fi

set -a
# shellcheck disable=SC1091
source .env
set +a

mkdir -p ./private-storage/documents ./private-storage/doctors ./private-storage/departments ./private-storage/patient-stories

exec ./mvnw spring-boot:run "$@"