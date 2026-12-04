#!/usr/bin/env bash
# Adds a module template to the `apply:` list of every module.yaml under a folder (skips modules that have it).
#
#   ktc-templates/add-base-template.sh                                    # base template, whole repo
#   ktc-templates/add-base-template.sh howzapp-new-backend base-server    # server template, new backend only
#
# `base` goes first in `apply:`; any other template goes right after `base` (or first if base is missing).
set -euo pipefail

ROOT_DIR="${1:-.}"
NAME="${2:-base}"
TEMPLATE="//ktc-templates/${NAME}.module-template.yaml"
BASE="//ktc-templates/base.module-template.yaml"

find "$ROOT_DIR" -name "module.yaml" -not -path "*/build/*" -print0 | while IFS= read -r -d '' file; do
  if yq -e ".apply[]? | select(. == \"$TEMPLATE\")" "$file" >/dev/null 2>&1; then
    echo "Skipped (already present): $file"
  elif [ "$NAME" = "base" ]; then
    yq -i ".apply = [\"$TEMPLATE\"] + (.apply // [])" "$file"
    echo "Updated: $file"
  else
    yq -i "(.apply // []) as \$a | .apply = ([\$a[] | select(. == \"$BASE\")] + [\"$TEMPLATE\"] + [\$a[] | select(. != \"$BASE\")])" "$file"
    echo "Updated: $file"
  fi
done
