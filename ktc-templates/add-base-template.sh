#!/usr/bin/env bash
set -euo pipefail

TEMPLATE="//base.module-template.yaml"
ROOT_DIR="${1:-.}"

find "$ROOT_DIR" -name "module.yaml" -print0 | while IFS= read -r -d '' file; do
  if yq -e ".apply[]? | select(. == \"$TEMPLATE\")" "$file" >/dev/null 2>&1; then
    echo "Skipped (already present): $file"
  else
    yq -i ".apply = [\"$TEMPLATE\"] + (.apply // [])" "$file"
    echo "Updated: $file"
  fi
done
