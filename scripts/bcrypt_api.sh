#!/usr/bin/env bash
set -euo pipefail

# 依赖：项目已启动（dev profile），端口默认 8080
# 用法：
#   scripts/bcrypt_api.sh hash 123456
#   scripts/bcrypt_api.sh verify 123456 '$2a$10$...'

BASE_URL="${BASE_URL:-http://localhost:8080}"

cmd="${1:-}"
shift || true

case "$cmd" in
  hash)
    plain="${1:-}"
    if [[ -z "$plain" ]]; then
      echo "缺少参数：plainPassword" >&2
      exit 1
    fi
    curl -sS "${BASE_URL}/api/v1/dev/bcrypt/hash" \
      -H 'Content-Type: application/json' \
      -d "{\"password\":\"${plain}\"}"
    echo
    ;;
  verify)
    plain="${1:-}"
    hash="${2:-}"
    if [[ -z "$plain" || -z "$hash" ]]; then
      echo "缺少参数：plainPassword / bcryptHash" >&2
      exit 1
    fi
    curl -sS "${BASE_URL}/api/v1/dev/bcrypt/verify" \
      -H 'Content-Type: application/json' \
      -d "{\"password\":\"${plain}\",\"hash\":\"${hash}\"}"
    echo
    ;;
  *)
    echo "Usage: $0 {hash|verify} ..." >&2
    exit 1
    ;;
esac

