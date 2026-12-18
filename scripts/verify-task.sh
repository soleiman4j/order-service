#!/usr/bin/env bash
set -euo pipefail

TASK_ID="${1:-ALL}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== order-service Verification ==="
echo "Task      : $TASK_ID"
echo "Workspace : $ROOT_DIR"
echo "UTC Time  : $(date -u '+%Y-%m-%d %H:%M:%S UTC')"
echo ""

if [ -f "docs/requirements/orderflow-requirements-fa.html" ]; then
  echo "[OK] Found docs/requirements/orderflow-requirements-fa.html"
else
  echo "[WARN] Missing docs/requirements/orderflow-requirements-fa.html"
fi

if [ -f "docker-compose.yml" ]; then
  if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
    docker compose config -q && echo "[OK] docker-compose.yml validated"
  else
    echo "[SKIP] docker compose CLI not available"
  fi
fi

if [ -f "pom.xml" ]; then
  if command -v ./mvnw >/dev/null 2>&1; then
    ./mvnw -B test
  elif command -v mvn >/dev/null 2>&1; then
    mvn -B test
  else
    echo "[SKIP] Maven not found in PATH"
  fi
fi

echo ""
echo "=== Done: $TASK_ID ==="