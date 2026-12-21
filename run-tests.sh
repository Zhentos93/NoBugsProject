#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

profile=${1:-api}
case "$profile" in
  api|ui) ;;
  *) echo "Использование: ./run-tests.sh [api|ui]" >&2; exit 2 ;;
esac

image="${IMAGE_NAME:-nbank-tests}:latest"
# В сборку передаём только общие настройки без адресов и учётных данных.
config=src/main/resources/config.properties
settings=$(grep -E '^(apiVersion|browser|browserVersion|browserSize)=' "$config")
docker build --build-arg "TEST_SETTINGS=$settings" -t "$image" .
mkdir -p test-output
output=$(mktemp -d "$PWD/test-output/$(date +%Y%m%d_%H%M%S)-$profile-XXXXXX")
mkdir -p "$output"/{logs,results,report}
echo "Результаты запуска: $output"

# Учётные данные локального учебного стенда передаём только при запуске.
export ADMIN_USERNAME=${ADMIN_USERNAME:-$(sed -n 's/^admin\.username=//p' "$config")}
export ADMIN_PASSWORD=${ADMIN_PASSWORD:-$(sed -n 's/^admin\.password=//p' "$config")}
: "${ADMIN_USERNAME:?Укажите ADMIN_USERNAME}" "${ADMIN_PASSWORD:?Укажите ADMIN_PASSWORD}"
exec docker run --rm \
  -v "$output/logs:/app/logs" \
  -v "$output/results:/app/target/surefire-reports" \
  -v "$output/report:/app/target/reports" \
  -e TEST_PROFILE="$profile" \
  -e ADMIN_USERNAME -e ADMIN_PASSWORD \
  -e APIBASEURL="${APIBASEURL:-http://host.docker.internal:4111}" \
  -e UIBASEURL="${UIBASEURL:-http://host.docker.internal:3000}" \
  -e UIREMOTE="${UIREMOTE:-http://host.docker.internal:4444/wd/hub}" \
  -e BACKEND_VERSION=with_deletion \
  "$image"
