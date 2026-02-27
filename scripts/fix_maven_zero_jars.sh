#!/usr/bin/env bash
set -euo pipefail

# 用于修复 Maven 下载出 0 字节 jar 导致的启动报错（ClassNotFound / FileNotFound）
# 现象示例：Downloaded ... (0 B at 0 B/s)
#
# 说明：
# - 默认清理 ~/.m2/repository 下所有 0 字节文件（通常就是损坏的 jar / pom / sha1）
# - 清理后建议加 -U 重新拉取依赖

REPO="${M2_REPO:-$HOME/.m2/repository}"

if [[ ! -d "$REPO" ]]; then
  echo "未找到本地仓库目录：$REPO" >&2
  exit 1
fi

echo "检查 0 字节文件：$REPO"
zero_files_count="$(find "$REPO" -type f -size 0 | wc -l | tr -d ' ')"
if [[ "$zero_files_count" == "0" ]]; then
  echo "未发现 0 字节文件，无需清理。"
  exit 0
fi

echo "发现 $zero_files_count 个 0 字节文件，将执行删除..."
find "$REPO" -type f -size 0 -print -delete

echo
echo "清理完成。建议重新构建/启动："
echo "  ./mvnw -U -DskipTests clean spring-boot:run"

