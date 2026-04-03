#!/usr/bin/env bash
set -euo pipefail

: "${DEPLOY_DIR:?DEPLOY_DIR is required}"

cd "$DEPLOY_DIR"

if [ ! -f .previous_image ]; then
  echo "no previous image found"
  exit 1
fi

export APP_IMAGE="$(cat .previous_image)"
docker compose up -d

echo "rollback completed to $APP_IMAGE"
