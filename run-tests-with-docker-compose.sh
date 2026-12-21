#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

readonly MAX_SAVED_RUNS=20
readonly project=nbank-full-tests
readonly infra=infra/docker_compose
mode=${1-full}
if (( $# > 1 )) || [[ $# == 1 && $mode != api && $mode != ui ]]; then
    echo "Использование: ./run-tests-with-docker-compose.sh [api|ui]" >&2
    exit 2
fi

config=src/main/resources/config.properties
image="${IMAGE_NAME:-nbank-tests}:latest"
history="$PWD/test-output/$mode"
lock="$PWD/test-output/.full-lock"
locked=false
started=false
active=
child=
status=0
network=(--network bridge)
compose=(docker compose -p "$project" -f "$infra/docker-compose.yml")

cleanup() {
    local code=$?
    trap - EXIT
    trap '' INT TERM
    set +e
    if [[ -n $child ]]; then
        kill -TERM "$child" 2>/dev/null
        docker rm -f "$active" >/dev/null 2>&1 || true
        wait "$child" 2>/dev/null
    fi
    if $started; then
        echo ">>> Остановка тестового стенда"
        if ! "${compose[@]}" down; then
            echo "Не удалось остановить стенд $project" >&2
            (( code != 0 )) || code=1
        fi
    fi
    if $locked; then
        if ! rmdir "$lock" && (( code == 0 )); then code=1; fi
    fi
    echo ">>> Итоговый код завершения: $code"
    exit "$code"
}

prepare() {
    if ! mkdir "$lock"; then
        echo "Полный прогон уже выполняется или недоступен каталог блокировки." >&2
        exit 1
    fi
    locked=true
    local running previous networks
    running=$(docker ps -q --filter label=com.docker.compose.project=nobugsproject)
    previous=$(docker ps -aq --filter "label=com.docker.compose.project=$project")
    networks=$(docker network ls --filter 'name=^nbank-network$' --format '{{.Name}}')
    if [[ -n $running || -n $previous ]]; then
        echo "Стенд NBank уже запущен или остались контейнеры $project. Запуск отменён." >&2
        exit 1
    fi
    export NBANK_EXTERNAL_NETWORK=false
    if [[ $networks == nbank-network ]]; then
        local attached
        attached=$(docker network inspect nbank-network --format '{{len .Containers}}')
        if [[ $attached != 0 ]]; then
            echo "Сеть nbank-network занята. Запуск отменён." >&2
            exit 1
        fi
        export NBANK_EXTERNAL_NETWORK=true
    fi
    # Для остановленного локального стенда сохраняем контейнеры и его сеть.
    started=true
    BACKEND_VERSION=with_deletion bash "$infra/restart_docker.sh" --full-tests
    network=(--network nbank-network)
    APIBASEURL=http://backend:4111
    UIBASEURL=http://nginx:80
    SELENOID_URL=http://selenoid:4444
    SELENOID_UI_URL=http://selenoid-ui:8080
    UIREMOTE="$SELENOID_URL/wd/hub"
}

build_image() {
    local settings
    echo ">>> Сборка $image"
    settings=$(grep -E '^(apiVersion|browser|browserVersion|browserSize)=' "$config")
    docker build -f infra/test_image/Dockerfile --build-arg "TEST_SETTINGS=$settings" -t "$image" .
}

run_profile() {
    local profile=$1 output=$2 code=0
    mkdir -p "$output"/{logs,results,report}
    echo ">>> Запуск $profile. Результаты: $output"
    active="nbank-$profile-${run##*/}"
    docker run --rm --name "$active" "${network[@]}" \
        -v "$output/logs:/app/logs" \
        -v "$output/results:/app/target/surefire-reports" \
        -v "$output/report:/app/target/reports" \
        -e TEST_PROFILE="$profile" -e BACKEND_VERSION=with_deletion \
        -e ADMIN_USERNAME -e ADMIN_PASSWORD -e APIBASEURL -e UIBASEURL \
        -e SELENOID_URL -e SELENOID_UI_URL -e UIREMOTE "$image" &
    child=$!
    wait "$child" || code=$?
    child=
    active=
    echo ">>> $profile завершён с кодом $code"
    if (( status == 0 )); then status=$code; fi
}

rotate_results() (
    cd "$history" || return 1
    local dir marker count=0
    # Метка отличает завершённые запуски от активных и чужих каталогов.
    while IFS= read -r marker; do
        dir=${marker%/.completed}
        [[ $dir =~ ^[0-9]{8}_[0-9]{6}-[a-zA-Z0-9]{6}$ ]] || continue
        [[ ! -L $dir && -f $marker && ! -L $marker ]] || continue
        count=$((count + 1))
        if (( count > MAX_SAVED_RUNS )); then
            echo ">>> Удаление старого результата: $history/$dir"
            rm -rf -- "$dir" || return 1
        fi
    done < <(ls -1t ????????_??????-??????/.completed)
)

echo ">>> Проверка окружения ($mode)"
docker info >/dev/null
export ADMIN_USERNAME=${ADMIN_USERNAME:-$(sed -n 's/^admin\.username=//p' "$config")}
export ADMIN_PASSWORD=${ADMIN_PASSWORD:-$(sed -n 's/^admin\.password=//p' "$config")}
: "${ADMIN_USERNAME:?Укажите ADMIN_USERNAME}" "${ADMIN_PASSWORD:?Укажите ADMIN_PASSWORD}"
if [[ -L test-output || -L $history ]]; then
    echo "Каталог результатов не должен быть символьной ссылкой." >&2
    exit 1
fi
mkdir -p "$history"
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM
if [[ $mode == full ]]; then
    prepare
else
    APIBASEURL=${APIBASEURL:-http://host.docker.internal:4111}
    UIBASEURL=${UIBASEURL:-http://host.docker.internal:3000}
    SELENOID_URL=${SELENOID_URL:-http://host.docker.internal:4444}
    SELENOID_UI_URL=${SELENOID_UI_URL:-http://host.docker.internal:8080}
    UIREMOTE=${UIREMOTE:-${SELENOID_URL%/}/wd/hub}
fi
export APIBASEURL UIBASEURL SELENOID_URL SELENOID_UI_URL UIREMOTE
build_image
run=$(mktemp -d "$history/$(date -u +%Y%m%d_%H%M%S)-XXXXXX")
if [[ $mode == full ]]; then
    run_profile api "$run/api"
    run_profile ui "$run/ui"
else
    run_profile "$mode" "$run"
fi
touch "$run/.completed"
rotate_results || { (( status != 0 )) || status=1; }
exit "$status"
