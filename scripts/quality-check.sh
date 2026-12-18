#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== OrderFlow Quality & Scope Check ==="

echo "[1/3] Checking Git status and diff stats..."
if git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
  git status -s
  git diff --stat || true
else
  echo "[SKIP] Not a git repository"
fi

echo ""
echo "[2/3] Checking for obvious secret/credential leaks in tracked/source files..."
if command -v rg >/dev/null 2>&1; then
  rg -n --hidden --glob '!.git/**' --glob '!target/**' \
    '(BEGIN RSA PRIVATE KEY|BEGIN PRIVATE KEY|password\s*[:=]\s*["\x27][^"\x27]{4,}|secret\s*[:=]\s*["\x27][^"\x27]{4,})' \
    . || echo "[OK] No obvious hardcoded secret patterns matched"
else
  echo "[SKIP] ripgrep (rg) not installed"
fi

echo ""
echo "[3/3] Checking project structure..."
for path in "AGENTS.md" ".opencode/agents" ".opencode/skills" "docs/requirements/orderflow-requirements-fa.html" "pom.xml" "docker-compose.yml"; do
  if [ -e "$path" ]; then
    echo "[OK] $path"
  else
    echo "[MISSING] $path"
  fi
done

echo "=== Quality check complete ==="