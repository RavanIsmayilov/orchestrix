#!/usr/bin/env bash
# Put the version that runs in test into the production settings: scripts/promote.sh
# Commit the change in a pull request, then sync orchestrix-prod in Argo CD.
set -euo pipefail
cd "$(dirname "$0")/../deploy/environments"

tag=$(sed -n 's/^  tag: //p' test.yaml)
sed -i.bak "s/^  tag: .*/  tag: $tag/" prod.yaml && rm prod.yaml.bak
git diff --stat -- prod.yaml
echo "production is set to $tag"
