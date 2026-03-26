#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Convert only "PPT-like" markdown files to PPTX.

Target files:
  docs/*答辩PPT*.md

Usage:
  bash scripts/md_to_ppt_pptonly.sh [OUTPUT_DIR] [--reference TEMPLATE_PPTX] [--slide-level N] [--list]
  bash scripts/md_to_ppt_pptonly.sh --help

Examples:
  bash scripts/md_to_ppt_pptonly.sh
  bash scripts/md_to_ppt_pptonly.sh output/pptx --reference template.pptx
  bash scripts/md_to_ppt_pptonly.sh --list
EOF
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "$PROJECT_ROOT"

output_dir="output/pptx"
reference_doc=""
slide_level="2"
list_only="0"

while [[ $# -gt 0 ]]; do
  case "$1" in
    -h|--help)
      usage
      exit 0
      ;;
    --reference)
      if [[ $# -lt 2 ]]; then
        echo "Missing value for --reference" >&2
        exit 1
      fi
      reference_doc="$2"
      shift 2
      ;;
    --slide-level)
      if [[ $# -lt 2 ]]; then
        echo "Missing value for --slide-level" >&2
        exit 1
      fi
      slide_level="$2"
      shift 2
      ;;
    --list)
      list_only="1"
      shift
      ;;
    --*)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
    *)
      output_dir="$1"
      shift
      ;;
  esac
done

shopt -s nullglob
files=(docs/*答辩PPT*.md)

if [[ ${#files[@]} -eq 0 ]]; then
  echo "No files matched pattern: docs/*答辩PPT*.md" >&2
  exit 1
fi

echo "Matched ${#files[@]} file(s):"
for f in "${files[@]}"; do
  echo " - $f"
done

if [[ "$list_only" == "1" ]]; then
  exit 0
fi

cmd=(bash scripts/md_to_ppt.sh "docs/*答辩PPT*.md" "$output_dir" --slide-level "$slide_level")
if [[ -n "$reference_doc" ]]; then
  cmd+=(--reference "$reference_doc")
fi

"${cmd[@]}"

