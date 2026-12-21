#!/bin/bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_NAME="nobugsproject"
if [[ ${1:-} == --full-tests ]]; then
    PROJECT_NAME=nbank-full-tests
    shift
fi
COMPOSE=(docker compose --project-name "$PROJECT_NAME" --project-directory "$SCRIPT_DIR" -f "$SCRIPT_DIR/docker-compose.yml")
BACKEND_VERSION="${BACKEND_VERSION:-with_deletion}"
case "$BACKEND_VERSION" in
    with_deletion) ;;
    with_database|with_database_with_fix|with_fraud_check_with_transfer_fix)
        export BACKEND_VERSION
        COMPOSE+=(-f "$SCRIPT_DIR/docker-compose.db.yml")
        if [ "$BACKEND_VERSION" = with_fraud_check_with_transfer_fix ]; then
            COMPOSE+=(-f "$SCRIPT_DIR/docker-compose.fraud.yml")
        fi
        ;;
    *) echo "Неизвестный тег NBank: $BACKEND_VERSION" >&2; exit 1 ;;
esac
STARTED=false

fail() {
    echo "Ошибка: $*" >&2
    exit 1
}

on_error() {
    local status="$1"
    local line="$2"
    trap - ERR
    echo "Ошибка выполнения скрипта в строке $line (код $status)." >&2
    if [ "$STARTED" = true ]; then
        "${COMPOSE[@]}" ps -a >&2 || true
        "${COMPOSE[@]}" logs --no-color --tail 60 >&2 || true
    fi
    exit "$status"
}

trap 'on_error "$?" "$LINENO"' ERR

[ "$#" -eq 0 ] || fail "Скрипт запускает весь стенд и не принимает аргументы."
for dependency in docker jq curl; do
    command -v "$dependency" >/dev/null 2>&1 || fail "Установите зависимость: $dependency."
done
docker compose version >/dev/null
docker info >/dev/null

echo ">>> Проверка конфигурации"
"${COMPOSE[@]}" config --quiet
compose_config="$("${COMPOSE[@]}" config --format json)"
jq -e 'type == "object" and length > 0 and all(.[]; .default as $version | .versions | has($version))' \
    "$SCRIPT_DIR/config/browsers.json" >/dev/null
backend_image="$(jq -er '.services.backend.image' <<< "$compose_config")"
[ "$backend_image" = "nobugsme/nbank:$BACKEND_VERSION" ] ||
    fail "Ожидался тег $BACKEND_VERSION, в Compose указан образ $backend_image."
images="$(jq -er '[.[] | .versions[] | .image] | unique | .[] | select(type == "string" and length > 0)' "$SCRIPT_DIR/config/browsers.json")"

# Занятые порты допустимы только у контейнеров этого Compose-проекта.
running_ids="$(docker ps -q)"
containers='[]'
if [ -n "$running_ids" ]; then
    containers="$(docker inspect $running_ids)"
fi
ports="$(printf '%s' "$compose_config" | jq -r '[.services[].ports[]?.published] | unique | .[]')"
while IFS= read -r port; do
    if ( : > "/dev/tcp/127.0.0.1/$port" ) >/dev/null 2>&1; then
        if ! printf '%s' "$containers" | jq -e --arg project "$PROJECT_NAME" --arg port "$port" \
            'any(.[]; .Config.Labels["com.docker.compose.project"] == $project and
                any((.NetworkSettings.Ports // {} | .[]? // [])[]; .HostPort == $port))' >/dev/null; then
            fail "Порт $port занят вне проекта $PROJECT_NAME. Остановите соответствующий процесс или старый контейнер. Для порта 3000 проверьте локальный npm start."
        fi
    fi
done <<< "$ports"

echo ">>> Загрузка образов сервисов"
"${COMPOSE[@]}" pull
echo ">>> Загрузка образов браузеров"
while IFS= read -r browser_image; do
    docker pull --platform linux/amd64 "$browser_image"
done <<< "$images"

# Повторный запуск сохраняет каталог логов и сеть для браузерных контейнеров.
mkdir -p "$SCRIPT_DIR/logs"
echo ">>> Перезапуск всего стенда"
STARTED=true
"${COMPOSE[@]}" up -d --force-recreate --wait --wait-timeout 180
"${COMPOSE[@]}" exec -T nginx nginx -t

echo ">>> Проверка HTTP-готовности"
deadline=$((SECONDS + 180))
checks=(
    "http://localhost:4111/api/v1/admin/users|401"
    "http://localhost:3000/|200"
    "http://localhost:3000/login|200"
    "http://localhost:3000/api/v1/admin/users|401"
    "http://localhost:4444/status|200"
    "http://localhost:8080/|200"
)
for check in "${checks[@]}"; do
    url="${check%|*}"
    expected="${check##*|}"
    while true; do
        code="$(curl --silent --output /dev/null --write-out '%{http_code}' --connect-timeout 2 --max-time 5 "$url")" || code='000'
        if [ "$code" = "$expected" ]; then
            break
        fi
        if [ "$SECONDS" -ge "$deadline" ]; then
            echo "Не дождались $url: ожидался HTTP $expected, получен $code." >&2
            false
        fi
        sleep 2
    done
done

if [ "$BACKEND_VERSION" != with_deletion ]; then
    "${COMPOSE[@]}" exec -T postgres psql -U postgres -d nbank -v ON_ERROR_STOP=1 \
        -c 'SELECT id FROM customers LIMIT 0; SELECT balance FROM accounts LIMIT 0; SELECT amount FROM transactions LIMIT 0;'
fi
echo ">>> Стенд готов ($BACKEND_VERSION)"
echo "NBank: http://localhost:3000"
echo "API: http://localhost:4111/api/v1/"
echo "WebDriver: http://localhost:4444/wd/hub"
echo "Selenoid UI: http://localhost:8080"
echo "Логи браузеров: $SCRIPT_DIR/logs"
