#!/usr/bin/env bash
set -euo pipefail

# 不依赖启动项目，直接用 Maven exec 运行 Java 工具类生成/校验 BCrypt
# 用法：
#   scripts/bcrypt_cli.sh hash 123456
#   scripts/bcrypt_cli.sh verify 123456 '$2a$10$...'

cmd="${1:-}"
shift || true

case "$cmd" in
  hash)
    plain="${1:-}"
    if [[ -z "$plain" ]]; then
      echo "缺少参数：plainPassword" >&2
      exit 1
    fi
    ./mvnw -q -DskipTests compile exec:java \
      -Dexec.mainClass="com.student.tools.BcryptCli" \
      -Dexec.args="hash ${plain}"
    ;;
  verify)
    plain="${1:-}"
    hash="${2:-}"
    if [[ -z "$plain" || -z "$hash" ]]; then
      echo "缺少参数：plainPassword / bcryptHash" >&2
      exit 1
    fi
    ./mvnw -q -DskipTests compile exec:java \
      -Dexec.mainClass="com.student.tools.BcryptCli" \
      -Dexec.args="verify ${plain} ${hash}"
    ;;
  *)
    echo "Usage: $0 {hash|verify} ..." >&2
    exit 1
    ;;
esac

