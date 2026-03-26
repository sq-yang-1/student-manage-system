#!/usr/bin/env bash
set -euo pipefail

usage() {
  cat <<'EOF'
Convert Markdown files to PPTX using pandoc.

Usage:
  scripts/md_to_ppt.sh [all|INPUT_MD_OR_GLOB] [OUTPUT_DIR] [--reference TEMPLATE_PPTX] [--slide-level N]
  scripts/md_to_ppt.sh --help

Defaults:
  INPUT_MD_OR_GLOB: all (expands to docs/*.md)
  OUTPUT_DIR:       output/pptx
  slide level:      2 (treats "##" as slide boundary)

Examples:
  scripts/md_to_ppt.sh
  scripts/md_to_ppt.sh "docs/答辩PPT_最终可展示版_逐页排版稿.md"
  scripts/md_to_ppt.sh all output/pptx --reference template.pptx
  scripts/md_to_ppt.sh "docs/*.md" output/pptx --slide-level 2
EOF
}

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "$PROJECT_ROOT"

input="${1:-all}"
if [[ "${input}" == "-h" || "${input}" == "--help" ]]; then
  usage
  exit 0
fi
shift || true

output_dir="${1:-output/pptx}"
if [[ "${output_dir}" == "--reference" || "${output_dir}" == "--slide-level" || "${output_dir}" == "-h" || "${output_dir}" == "--help" ]]; then
  output_dir="output/pptx"
else
  shift || true
fi

reference_doc=""
slide_level="2"

while [[ $# -gt 0 ]]; do
  case "$1" in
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
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Unknown argument: $1" >&2
      usage >&2
      exit 1
      ;;
  esac
done

if ! command -v pandoc >/dev/null 2>&1; then
  echo "pandoc is not installed." >&2
  echo "Install it with: brew install pandoc" >&2
  exit 127
fi

if [[ -n "$reference_doc" && ! -f "$reference_doc" ]]; then
  echo "Reference template not found: $reference_doc" >&2
  exit 1
fi

mkdir -p "$output_dir"

shopt -s nullglob
declare -a files=()

if [[ "$input" == "all" ]]; then
  files=(docs/*.md)
else
  if [[ "$input" == *"*"* || "$input" == *"?"* || "$input" == *"["* ]]; then
    files=($input)
  else
    files=("$input")
  fi
fi

if [[ ${#files[@]} -eq 0 ]]; then
  echo "No markdown files found for input: $input" >&2
  exit 1
fi

count=0
for md in "${files[@]}"; do
  if [[ ! -f "$md" ]]; then
    echo "Skip non-file path: $md" >&2
    continue
  fi

  base="$(basename "$md")"
  name="${base%.*}"
  out="${output_dir}/${name}.pptx"

  cmd=(pandoc "$md" -f gfm -t pptx "--slide-level=${slide_level}" -o "$out")
  if [[ -n "$reference_doc" ]]; then
    cmd+=("--reference-doc=${reference_doc}")
  fi

  "${cmd[@]}"
  echo "Generated: $out"
  count=$((count + 1))
done

if [[ "$count" -eq 0 ]]; then
  echo "No files were converted." >&2
  exit 1
fi

echo "Done. Converted ${count} file(s) to ${output_dir}"
echo "Note: Mermaid blocks are not rendered as diagrams by default in pptx."

