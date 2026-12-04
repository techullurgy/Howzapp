#!/bin/bash
# Usage: ./script.sh <mode>
#   mode 1 -> product.platforms: ["android", "iosArm64", "iosSimulatorArm64", "jvm"]
#   mode 2 -> product.platforms: ["android", "jvm"]

set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 <mode>" >&2
  exit 1
fi

mode="$1"

case "$mode" in
  1) platforms='["android", "iosArm64", "iosSimulatorArm64", "jvm"]' ;;
  2) platforms='["android", "jvm"]' ;;
  *)
    echo "Error: mode must be 1 or 2 (got '$mode')" >&2
    exit 1
    ;;
esac

# 1) Delete any build folders under the current directory
echo "Removing build folders under $(pwd)..."
find . -type d -name build -prune -print -exec rm -rf {} +

# 2) Update product.platforms only where product.type is kmp/lib
find . -type f -name module.yaml -print0 | while IFS= read -r -d '' file; do
  if yq -e '.product.type == "kmp/lib"' "$file" > /dev/null 2>&1; then
    echo "Updating $file"
    yq -i ".product.platforms = $platforms" "$file"
  else
    echo "Skipping $file (product.type is not kmp/lib)"
  fi
done

sed -i '' '/howzapp-frontend\/app\/iosApp/s/^\([[:space:]]*\)- /\1# - /' project.yaml

echo "Done."