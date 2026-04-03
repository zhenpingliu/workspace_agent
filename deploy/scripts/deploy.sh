#!/usr/bin/env bash
set -euo pipefail

: "${APP_IMAGE:?APP_IMAGE is required}"
: "${DEPLOY_DIR:?DEPLOY_DIR is required}"

cd "$DEPLOY_DIR"

PREVIOUS_IMAGE=""
if docker ps -a --format '{{.Names}}' | grep -q '^agent-poc$'; then
  PREVIOUS_IMAGE="$(docker inspect -f '{{.Config.Image}}' agent-poc || true)"
fi

if [ -n "$PREVIOUS_IMAGE" ]; then
  echo "$PREVIOUS_IMAGE" > .previous_image
fi

export APP_IMAGE

docker compose pull

docker compose up -d

for i in $(seq 1 20); do
  HEALTH_STATUS="$(docker inspect --format='{{if .State.Health}}{{.State.Health.Status}}{{else}}unknown{{end}}' agent-poc)"
  if [ "$HEALTH_STATUS" = "healthy" ]; then
    echo "deploy succeeded"
    exit 0
  fi
  if [ "$HEALTH_STATUS" = "unhealthy" ]; then
    break
  fi
  sleep 3
done

echo "health check failed, rolling back"
bash "$DEPLOY_DIR/rollback.sh"
exit 1
